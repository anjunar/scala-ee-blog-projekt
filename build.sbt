// Scala EE Blog: the blog tutorial (anjunar-blog-tutorial) on the Scala EE family, pure Scala, running on Node.js.
//
//   model/     the entities, the wire classes and the REST contracts (traits); shared by server and browser
//   backend/   the server: Servlet's Node.js engine, CDI, JAX-RS, the ORM over node-postgres, the JSON mapper, Security,
//              Mail. Linked to WebAssembly with JSPI, because the ORM's session waits for PostgreSQL in direct style.
//   frontend/  the pages in Scala EE UI's DSL; linked as an ES module the server imports to render pages (SSR)
//   client/    the browser's entry: hydrates what the server rendered
//
// Build the browser assets and the server with `sbt assets` (target/web, target/server); start with `npm start`.

import org.scalajs.linker.interface.{ESVersion, ModuleKind, OutputPatterns}

lazy val scalaV   = "3.9.0"
lazy val scalaEeV = "1.1.0-SNAPSHOT"
lazy val emberV   = "2.0.0-SNAPSHOT"

ThisBuild / organization := "com.anjunar"
ThisBuild / version      := "0.1.0-SNAPSHOT"
ThisBuild / scalaVersion := scalaV
ThisBuild / scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked")
// Reflection's api and runtime have to be of one release on every class path; the plug-ins bring 1.1.
ThisBuild / dependencyOverrides ++= Seq(
  "com.anjunar" %% "scala-ee-reflection-api"     % scalaEeV,
  "com.anjunar" %% "scala-ee-reflection-runtime" % scalaEeV
)

def ee(name: String): ModuleID = "com.anjunar" %% name % scalaEeV

ThisBuild / scalafixDependencies += "com.anjunar" %% "scala-ee-ui-rules" % scalaEeV

lazy val scalaJavaTime = "io.github.cquiroz" %% "scala-java-time" % "2.6.0"
lazy val secureRandom  = ("org.scala-js" %% "scalajs-java-securerandom" % "1.0.0").cross(CrossVersion.for3Use2_13)
lazy val munit         = "org.scalameta" %% "munit" % "1.2.0" % Test

lazy val root = project
  .in(file("."))
  .aggregate(model, backend, frontend, client)
  .settings(name := "scala-ee-blog-projekt", publish / skip := true)

/** Entities, wire classes and contracts: Scala.js only, linked into the server (WebAssembly) and the browser (JS). */
lazy val model = project
  .in(file("model"))
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(
    name            := "scala-ee-blog-model",
    reflectionScope := ReflectionScope.Annotated,
    libraryDependencies ++= Seq(
      ee("scala-ee-orm-api"),
      ee("scala-ee-json-mapper"),
      ee("scala-ee-validation"),
      ee("scala-ee-jax-rs-api"),
      "com.anjunar" %% "scalajs-ember-markdown" % emberV,
      scalaJavaTime,
      munit
    )
  )

/** WebAssembly with JSPI, an ES module (`main.mjs`), as Scala EE Servlet and the ORM link their Node.js programs. */
lazy val wasmLinking = Seq(
  scalaJSUseMainModuleInitializer := true,
  scalaJSLinkerConfig ~= (_.withModuleKind(ModuleKind.ESModule)
    .withESFeatures(_.withESVersion(ESVersion.ES2022).withUseWebAssembly(true))
    .withOutputPatterns(OutputPatterns.fromJSFile("%s.mjs"))
    .withWasmFeatures(_.withUseJSPI(true)))
)

lazy val backend = project
  .in(file("backend"))
  .dependsOn(model)
  .enablePlugins(ScalaJSPlugin, ScalaEeCdiPlugin)
  .settings(
    name            := "scala-ee-blog-backend",
    reflectionScope := ReflectionScope.Annotated,
    cdiApplication  := true,
    libraryDependencies ++= Seq(
      ee("scala-ee-servlet"),
      ee("scala-ee-servlet-cdi"),
      ee("scala-ee-jax-rs"),
      ee("scala-ee-jax-rs-cdi"),
      ee("scala-ee-jax-rs-servlet"),
      ee("scala-ee-jax-rs-json-mapper"),
      ee("scala-ee-json-mapper-cdi"),
      ee("scala-ee-json-mapper-time"),
      ee("scala-ee-json-mapper-validation-cdi"),
      ee("scala-ee-validation-cdi"),
      ee("scala-ee-orm-core"),
      ee("scala-ee-orm-node"),
      ee("scala-ee-orm-cdi"),
      ee("scala-ee-orm-rs"),
      ee("scala-ee-orm-rs-json"),
      ee("scala-ee-orm-json-mapper"),
      ee("scala-ee-orm-validation"),
      ee("scala-ee-orm-ddl"),
      ee("scala-ee-security"),
      ee("scala-ee-security-cdi"),
      ee("scala-ee-mail"),
      ee("scala-ee-mail-smtp"),
      secureRandom,
      munit
    ),
    Compile / mainClass := Some("com.anjunar.blog.server.ServerMain"),
    wasmLinking
  )

/** The pages: one module for the browser's bundle and the server's rendering. */
lazy val frontend = project
  .in(file("frontend"))
  .dependsOn(model)
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(
    name            := "scala-ee-blog-frontend",
    reflectionScope := ReflectionScope.Annotated,
    libraryDependencies ++= Seq(
      ee("scala-ee-ui-browser"),
      ee("scala-ee-ui-browser-router"),
      ee("scala-ee-ui-browser-forms"),
      ee("scala-ee-ui-browser-controls"),
      ee("scala-ee-ui-ssr"),
      ee("scala-ee-ui-rest"),
      ee("scala-ee-jax-rs-client"),
      ee("scala-ee-jax-rs-json-mapper"),
      ee("scala-ee-orm-json-mapper"),
      ee("scala-ee-json-mapper-time"),
      "com.anjunar" %% "scalajs-ember-control" % emberV,
      secureRandom,
      munit
    ),
    scalaJSUseMainModuleInitializer := false,
    scalaJSLinkerConfig ~= (_.withModuleKind(ModuleKind.ESModule)
      .withESFeatures(_.withESVersion(ESVersion.ES2021))
      .withOutputPatterns(OutputPatterns.fromJSFile("%s.mjs")))
  )

lazy val client = project
  .in(file("client"))
  .dependsOn(frontend)
  .enablePlugins(ScalaJSPlugin, ScalaEeReflectionPlugin)
  .settings(
    name                            := "scala-ee-blog-client",
    reflectionScope                 := ReflectionScope.Annotated,
    scalaJSUseMainModuleInitializer := true,
    scalaJSLinkerConfig ~= (_.withModuleKind(ModuleKind.ESModule)
      .withESFeatures(_.withESVersion(ESVersion.ES2021)))
  )

/** The server program and the browser's assets under target/: server/ (main.mjs + wasm), web/ (the client's bundle,
  * styles, fonts), ssr/ (the pages for the server's rendering).
  */
lazy val assets = taskKey[File]("Links server, pages and client and copies them under target/.")
assets / aggregate := false
assets := Def.uncached {
  val _      = (backend / Compile / fastLinkJS).value
  val _      = (frontend / Compile / fastLinkJS).value
  val _      = (client / Compile / fastLinkJS).value
  val base   = (LocalRootProject / baseDirectory).value
  val out    = base / "target" / "app"
  val server = (backend / Compile / fastLinkJS / scalaJSLinkerOutputDirectory).value
  val ssr    = (frontend / Compile / fastLinkJS / scalaJSLinkerOutputDirectory).value
  val web    = (client / Compile / fastLinkJS / scalaJSLinkerOutputDirectory).value
  IO.delete(out)
  IO.copyDirectory(server, out / "server")
  IO.copyDirectory(ssr, out / "ssr")
  IO.copyDirectory(web, out / "web")
  IO.copyDirectory((frontend / Compile / resourceDirectory).value / "web", out / "web")
  // The editor's icon font: a font file from npm (@fontsource/material-icons), no code.
  val iconFont = base / "node_modules" / "@fontsource" / "material-icons" / "files" / "material-icons-latin-400-normal.woff2"
  require(iconFont.isFile, "Run npm ci before building the assets.")
  IO.copyFile(iconFont, out / "web" / "material-icons.woff2")
  IO.copyFile(iconFont.getParentFile.getParentFile / "LICENSE", out / "web" / "material-icons-LICENSE.txt")
  out
}
