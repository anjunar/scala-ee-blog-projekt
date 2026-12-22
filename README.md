# Scala EE Blog

The application of the Scala EE tutorial: a blog with posts in two languages, editors who sign in, an editor for
Markdown, and pages rendered on the server. It is pure Scala from the database to the browser, on the
[Scala EE family](https://docs.anjunar.com/en/start/family). One code base gives three servers: on Node.js, linked to
WebAssembly; on the JVM; and as a GraalVM native image. The browser's program and the server share the model and the
REST contracts.

**Documentation: the tutorial at [docs.anjunar.com/en/tutorial](https://docs.anjunar.com/en/tutorial)** walks through
this code in nine chapters, from the model to the three platforms.

## Modules

| Module | Platforms | Contents |
|---|---|---|
| `model` | JVM, Scala.js | the roots, the wire classes, the REST contracts as traits |
| `backend` | JVM (and native image), Node.js | CDI beans, resources, security, mail, the page renderer; the platform objects in `src/main/scalajvm` and `src/main/scalajs` |
| `frontend` | browser, Node.js | the pages in Scala EE UI's DSL, the router, the forms, the translations |
| `client` | browser | the browser's entry: takes over what the server rendered |

It uses the ORM, the JSON mapper, Validation, JAX-RS, Servlet, CDI, Security, Mail and UI of the family, and the rich
text editor scalajs-ember 2.0.

## Building and running

sbt 2.1.2, JDK 25, Node.js 26 and a PostgreSQL. The family's 1.1.0 and scalajs-ember 2.0.0 come from
Maven Central.

For a first application of your own, start smaller, with the template:
[`sbt new anjunar/scala-ee.g8`](https://github.com/anjunar/scala-ee.g8).

Create an empty database, for example with `createdb scala_ee_blog`; the server creates its tables at the first start.
Name it, and the first administrator, in the environment; the password needs 15 characters at least. In PowerShell:

```powershell
$env:BLOG_DATABASE_URL   = "postgres://user:password@127.0.0.1:5432/scala_ee_blog"
$env:BLOG_ADMIN_EMAIL    = "admin@example.org"
$env:BLOG_ADMIN_PASSWORD = "a long password of your own"
```

and in a Unix shell:

```sh
export BLOG_DATABASE_URL=postgres://user:password@127.0.0.1:5432/scala_ee_blog
export BLOG_ADMIN_EMAIL=admin@example.org
export BLOG_ADMIN_PASSWORD="a long password of your own"
```

Then build and start:

```sh
npm ci
sbt assets
npm start
```

Open http://127.0.0.1:8095 and sign in under Account; Open editorial leads to the posts.

`sbt assets` first checks the mapping of the entities, without a database (`ormValidate`): a name in an annotation such as
`@Unique` that no member has stops the build. The tests, `run` and `package` of `backend` on the JVM do the same.

`assets` links the Node.js server, the pages for the server's rendering and the browser's bundle under `target/app`;
`npm start` runs the server on Node.js with the two paths in [`start.env`](start.env). It listens on 127.0.0.1:8095 and reads
its other settings from the environment:

| Variable | What it sets |
|---|---|
| `BLOG_DATABASE_URL` | the PostgreSQL connection string; by default a database `scala_ee_blog` on 127.0.0.1:54329 |
| `BLOG_HOST`, `BLOG_PORT` | where the server listens |
| `BLOG_ADMIN_EMAIL`, `BLOG_ADMIN_PASSWORD` | an administrator created at the start, unless the address has an account |
| `BLOG_SMTP_HOST`, `BLOG_SMTP_PORT`, `BLOG_SMTP_MODE` | the SMTP relay; without a host, registration and password resets answer 503 |
| `BLOG_PUBLIC_ORIGIN` | the origin that links in mails, feeds and the sitemap name |

[`ServerConfig.scala`](backend/src/main/scala/com/anjunar/blog/server/ServerConfig.scala) lists every setting. `assetsRelease` links with the optimizer.

### On the JVM

The same server starts on the JVM from the class path that `sbt jvmClasspath` writes. There the browser alone renders the
pages, and `BLOG_WEB_ROOT` names its files. After `sbt assets`, in PowerShell:

```powershell
sbt jvmClasspath
$env:BLOG_WEB_ROOT = "target/app/web"
java -cp (Get-Content target/app-jvm/classpath.txt -Raw).Trim() com.anjunar.blog.server.ServerMain
```

and in a Unix shell:

```sh
sbt jvmClasspath
BLOG_WEB_ROOT=target/app/web java -cp "$(cat target/app-jvm/classpath.txt)" com.anjunar.blog.server.ServerMain
```

`bench/native-image.ps1` builds the native image from the same class path.
[`bench/README.md`](bench/README.md) has the measurements of the three platforms.

## The copy in the documentation

The documentation's build `examples/blog` (repository `scala-ee-docs`) is a copy of this project with markers for the
code the chapters show. After a change here, that copy is made again by hand.

## Licence

MIT ([LICENSE](LICENSE)).
