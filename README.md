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

sbt 2.1.2, JDK 25, Node.js 26 and a PostgreSQL. The family's 1.1.0 comes from Maven Central.

> [!NOTE]
> The editor, scalajs-ember 2.0, is not released yet, and the build takes its 2.0.0-SNAPSHOT from the local Ivy
> repository. Until it is released, the blog does not build from a fresh clone. To start in a few minutes, use the
> template, which needs Maven Central only: [`sbt new anjunar/scala-ee.g8`](https://github.com/anjunar/scala-ee.g8).

```powershell
npm ci
sbt --server -batch assets
npm start
```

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

[`ServerConfig.scala`](backend/src/main/scala/com/anjunar/blog/server/ServerConfig.scala) lists every setting. `assetsRelease` links with the optimizer;
`jvmClasspath` writes the JVM server's class path, from which `bench/native-image.ps1` builds the native image.
[`bench/README.md`](bench/README.md) has the measurements of the three platforms.

## The copy in the documentation

The documentation's build `examples/blog` (repository `scala-ee-docs`) is a copy of this project with markers for the
code the chapters show. After a change here, that copy is made again by hand.

## Licence

MIT ([LICENSE](LICENSE)).
