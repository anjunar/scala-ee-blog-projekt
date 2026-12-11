package com.anjunar.blog.server.web

import java.nio.charset.StandardCharsets.UTF_8

import scala.scalajs.js
import scala.scalajs.js.annotation.JSImport
import scala.scalajs.js.typedarray.Uint8Array
import scala.util.control.NonFatal

import com.anjunar.blog.server.ServerConfig
import com.anjunar.blog.server.platform.{Bytes, Direct}
import com.anjunar.scalaee.cdi.context.ApplicationScoped
import com.anjunar.scalaee.cdi.inject.{Inject, Singleton}
import com.anjunar.scalaee.orm.{Database, Session}
import com.anjunar.scalaee.servlet.annotation.WebServlet
import com.anjunar.scalaee.servlet.http.{HttpServlet, HttpServletRequest, HttpServletResponse}

@js.native
@JSImport("node:fs", JSImport.Namespace)
private object NodeFs extends js.Object:
  def readFileSync(path: String): Uint8Array            = js.native
  def existsSync(path: String): Boolean                  = js.native
  def statSync(path: String): js.Dynamic                 = js.native

@js.native
@JSImport("node:url", JSImport.Namespace)
private object NodeUrl extends js.Object:
  def pathToFileURL(path: String): js.Dynamic = js.native

/** A page the server rendered: its HTML and status. */
final case class RenderedPage(html: String, status: Int)

/** The pages' module for the server (the frontend linked for Node.js): `renderPage(url, apiOrigin, publicOrigin)` answers a promise of
  * `{html, status}`. It reads the API over HTTP from this very server, as the original's GraalJS renderer did; on Node.js
  * the call waits in direct style while the event loop serves the API's requests.
  */
@Singleton
class PageRenderer @Inject() (config: ServerConfig):
  private var module: Option[js.Dynamic] = None
  private var active                     = 0

  def available: Boolean = config.ssrModule.isDefined

  def render(url: String): RenderedPage =
    require(url.startsWith("/") && !url.startsWith("//") && url.length <= 4096)
    if active >= 8 then return RenderedPage("The page is temporarily unavailable.\n", 503)
    active += 1
    try
      val loaded = module.getOrElse {
        val path  = config.ssrModule.get
        val value = Direct.await(js.`import`[js.Dynamic](NodeUrl.pathToFileURL(path).href.asInstanceOf[String]))
        module = Some(value)
        value
      }
      val origin = s"http://127.0.0.1:${config.port}"
      val result = Direct.await(loaded.renderPage(url, origin, config.publicOrigin).asInstanceOf[js.Promise[js.Dynamic]])
      RenderedPage(result.html.asInstanceOf[String], result.status.asInstanceOf[Int])
    finally active -= 1

/** Everything outside `/service` (the original's `FrontendHandler`): the browser's files, the pages (rendered on the
  * server where they are public), redirects, and the discovery documents under their public names.
  */
@WebServlet(urlPatterns = Array("/"))
class SiteServlet @Inject() (config: ServerConfig, database: Database, renderer: PageRenderer) extends HttpServlet:

  private val publicFile   = "/[A-Za-z0-9][A-Za-z0-9._-]*\\.(mjs|js|map|css|woff2|txt|wasm)".r
  private val accountPages = Set("/account", "/register", "/confirm", "/forgot-password", "/reset-password")
  private val editorialPost = "/editorial/posts/[0-9a-fA-F-]{36}(?:/edit|/translations/de)?".r
  private val postPage      = "/posts/[a-z0-9]+(?:-[a-z0-9]+)*".r
  private val errorPages    = Set("/sign-in-required", "/forbidden", "/bad-request", "/not-found", "/unavailable")
  private val discovery     = Set("/sitemap.xml", "/robots.txt", "/en/feed.xml", "/de/feed.xml")

  override protected def service(request: HttpServletRequest, response: HttpServletResponse): Unit =
    val path = request.requestURI
    val localized = path == "/en" || path.startsWith("/en/") || path == "/de" || path.startsWith("/de/")
    val route = if localized then path.drop(3) match
      case ""    => "/"
      case value => value
    else path
    val editorial = localized &&
      (route == "/editorial" || route == "/editorial/new" || route == "/editorial/relationships" ||
        editorialPost.matches(route))
    val privatePage = localized && (editorial || accountPages.contains(route))
    val redirect =
      if path == "/" || path == "/index.html" then Some("/en")
      else if path == "/feed.xml" then Some("/en/feed.xml")
      else if postPage.matches(path) then Some("/en" + path)
      else if localized && path.endsWith("/") && (route == "/" || postPage.matches(route.stripSuffix("/"))) then
        Some(path.stripSuffix("/"))
      else None
    val file  = publicFile.matches(path) && !discovery.contains(path)
    val known = localized || file || discovery.contains(path) || redirect.nonEmpty
    val head  = request.method == "HEAD"
    if !known then empty(response, 404, noindex = true)
    else if request.method != "GET" && !head then
      response.setHeader("Allow", "GET, HEAD")
      empty(response, 405)
    else if redirect.nonEmpty then
      response.status = 308
      response.setHeader("Location", redirect.get + request.queryString.filter(_.nonEmpty).fold("")("?" + _))
    else if discovery.contains(path) then
      val origin = config.publicOrigin
      val (body, kind) = database.readOnlySession {
        given Session = Session.current
        path match
          case "/sitemap.xml" => (Discovery.sitemap(origin), "application/xml; charset=UTF-8")
          case "/robots.txt"  => (Discovery.robots(origin), "text/plain; charset=UTF-8")
          case _              => (Discovery.feed(origin, path.substring(1, 3)), "application/atom+xml; charset=UTF-8")
      }
      send(response, 200, kind, body.getBytes(UTF_8), head)
    else if config.webRoot.forall(root => !NodeFs.existsSync(root)) then
      response.setHeader("X-Robots-Tag", "noindex")
      send(response, 503, "text/plain; charset=UTF-8", "Frontend assets are unavailable.\n".getBytes(UTF_8), head)
    else if file then
      val target = s"${config.webRoot.get}$path"
      if !NodeFs.existsSync(target) || !NodeFs.statSync(target).isFile().asInstanceOf[Boolean] then
        empty(response, 404, noindex = true)
      else
        response.setHeader("Cache-Control", "no-cache")
        send(response, 200, contentType(path), Bytes.fromUint8(NodeFs.readFileSync(target)), head)
    else if !privatePage && renderer.available then
      val url = path + request.queryString.filter(_.nonEmpty).fold("")("?" + _)
      val page =
        try renderer.render(url)
        catch
          case NonFatal(error) =>
            System.err.println(s"Public page rendering failed: ${error.getClass.getSimpleName}")
            RenderedPage("The page is temporarily unavailable.\n", 503)
      if page.status >= 400 then response.setHeader("X-Robots-Tag", "noindex")
      response.setHeader("Cache-Control", "no-store")
      response.setHeader("Referrer-Policy", "no-referrer")
      send(response, page.status, "text/html; charset=UTF-8", page.html.getBytes(UTF_8), head)
    else if !privatePage && route != "/" && !postPage.matches(route) && !errorPages.contains(route) then
      empty(response, 404, noindex = true)
    else
      val shell = new String(Bytes.fromUint8(NodeFs.readFileSync(s"${config.webRoot.get}/index.html")), UTF_8)
        .replace("<!--public-origin-->", s"""<meta name="application-origin" content="${config.publicOrigin}">""")
      response.setHeader("Cache-Control", if privatePage then "no-store" else "no-cache")
      response.setHeader("Referrer-Policy", "no-referrer")
      response.setHeader("X-Robots-Tag", "noindex")
      send(response, 200, "text/html; charset=UTF-8", shell.getBytes(UTF_8), head)

  private def contentType(path: String): String = path.substring(path.lastIndexOf('.') + 1) match
    case "mjs" | "js" => "text/javascript; charset=UTF-8"
    case "css"        => "text/css; charset=UTF-8"
    case "map"        => "application/json; charset=UTF-8"
    case "woff2"      => "font/woff2"
    case "wasm"       => "application/wasm"
    case _            => "text/plain; charset=UTF-8"

  private def empty(response: HttpServletResponse, status: Int, noindex: Boolean = false): Unit =
    response.status = status
    if noindex then response.setHeader("X-Robots-Tag", "noindex")
    response.contentLength = 0L

  private def send(response: HttpServletResponse, status: Int, kind: String, body: Array[Byte], head: Boolean): Unit =
    response.status = status
    response.contentType = kind
    response.setHeader("X-Content-Type-Options", "nosniff")
    response.contentLength = body.length.toLong
    if !head then response.outputStream.write(body)
