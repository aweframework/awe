---
id: protection-mechanism
title: Security mechanisms in Awe applications
sidebar_label: Protection mechanisms
---

<img style={{ width: "40%", margin: "10% 30% 10% 30%" }} 
    alt="AWE security" 
    src={require('@docusaurus/useBaseUrl').default('img/undraw_security.svg')}
/>

## Architecture
Awe is a server-side framework, where all of your application state, business and UI logic resides on the server. Unlike client driven frameworks, Awe apps never exposes its internals to the browser where vulnerabilities can be leveraged by an attacker.

It uses **`Spring Security`** utilities to manage and configure all safety-related aspects.

## 3rd party libraries
Always AWE constantly update dependencies to 3rd part libraries when security patches for them are released. When necessary, 
a new maintenance version of Awe is created to apply the fix. Furthermore, AWE has a public `SonarCloud` server to be 
audited and constantly adapt to new security flaws. 
You can check [here](https://sonarcloud.io/component_measures?id=aweframework_awe&metric=Security).

## Cross-Site Request Forgery (CSRF/XSRF)
All requests between the client and the server are included with a user session specific CSRF token. Awe handles all 
communication between the server and the client, so you do not need to remember to include the CSRF tokens manually.
```properties title="Security request headers"
Authorization: f910520d-28b8-4a2b-6e98-f32822bb1677
Sec-Fetch-Site: same-origin
X-XSRF-TOKEN: faad4d18-035a-4394-ab5f-be3bae2a1a09
Cookie: XSRF-TOKEN=faad4d18-035a-4394-ab5f-be3bae2a1a09; JSESSIONID=7177A217096E0BF9E4D47C967C74431D
```

## Cross-Site Scripting (XSS)
Awe has built-in protection against cross-site scripting (XSS) attacks. Awe converts all data to use HTML entities before 
the data is rendered in the user's browser.

The filtering is enabled by default, so adding the header typically just ensures it is enabled and instructs the browser 
what to do when a XSS attack is detected.

```properties
X-XSS-Protection=1; mode=block
```

## SSL and HTTPS
Awe always recommend developers to set up secure server endpoints and run all communication exclusively under HTTPS. 
Awe works out-of-the-box with HTTPS, and there is nothing for the developer to configure in your application code. 
Please refer to the documentation of your servlet container for details on how to set up HTTPS on your server.

## Data validation
In Awe application, the data binding API supports data validation on the server, which cannot be by-passed with client-side attacks.
However, awe has client-side validation action to do a double check and increase the responsiveness of the application, 
but the developer should be aware that these should be used purely for convenience, since they are easily circumvented in the browser. 
In addition, the developer is free to use any Java API for validating the data, including connecting to external services. 
There is also a built-in integration with Java’s Bean Validation (`JSR 303`) standard.

## SQL injections
Awe is a backend-agnostic UI framework, it doesn’t directly deal with backend access; instead, it uses a backend framework 
(e.g. Spring Data) to manage this. Awe provides mitigation for SQL injections using techniques like *Parameterized Queries* with QueryDSL. 
Internally uses `PreparedStatement`and *User data sanitization*.

```java title="QueryDsl Example"
QCustomer customer = new QCustomer("Foo");

SQLTemplates dialect = new HSQLDBTemplates(); // SQL-dialect
SQLQuery query = new SQLQueryImpl(connection, dialect); 
List<String> lastNames = query.from(customer)
    .where(customer.firstName.eq("Foo"))
    .list(customer.lastName);
```

```sql
SELECT c.last_name FROM customer c WHERE c.first_name = 'Foo'
```

## File access {#file-access}

Since AWE 4.13.3 a client only reaches the files it is given. This is what changes and what an application does:

- Every `/file/...` endpoint and the `get-file`, `file-info` and `delete-file` actions need an authenticated user. A
  public screen can no longer upload nor download files, and a `public` maintain launched by `/file/stream/maintain` or
  `/file/download/maintain` needs a session too.
- The token that names a file (`FileUtil.fileDataToString`) is signed with a key derived from
  `awe.security.master-key`, and `FileUtil.stringToFileData` refuses a token without a valid signature. The clients need
  no change. The nodes of an application, and the applications that exchange tokens, need the same
  [master key](#master-key). An application that stored tokens in its own tables reads them with
  `FileUtil.storedStringToFileData`, which must never receive a token sent by a client.
- The token expires 24 hours after it is issued: a screen left open longer uploads the file again or generates the
  report again. Change it with `awe.security.file-token-expiration` (for example `8h` or `7d`).
- The `destination` of an uploader is a folder of `awe.application.component.upload-file-path` and cannot leave it: an
  absolute destination (`/tmp`) is relative to it, as before, and one that climbs out of it with `..` is refused. Move
  the code that reads those files to the upload path: `FileService.getFullPath(fileData, false)` gives the folder. Only
  the files of the upload path can be deleted.
- An `upload-file-path` without a final separator (`/data/upload`) stored the files in sibling folders
  (`/data/uploaddocs`). They go under the upload path now (`/data/upload/docs`): move the stored ones.
- The log viewer, `/file/text` and `/file/stream` only read the files under the log path
  (`${logging.file.path}${awe.application.log.group}`) and the execution logs of the scheduler. An application that shows
  the logs of another folder declares a bean with it:

  ```java
  @Bean
  public LogDirectoryProvider batchLogDirectory() {
    return () -> Path.of("/var/log/batch");
  }
  ```

- The maintain target `view-pdf-report` only reads the files of `awe.application.paths.reports` and
  `awe.application.paths.reports-historic`. A `pdf-viewer` that shows other files uses its own maintain target, which
  builds the path in the server.
- A client cannot launch the maintain targets `SndRep`, `upsertUserAvatar`, `insertUserAvatar` and `updateUserAvatar`,
  by `/action`, `/file` nor `/api`, nor name them as the action or the report of a scheduler task. Java code launches
  them as before. A screen that launched `SndRep` uses the print action, or its own maintain target and service, which
  choose the files in the server. A client stores its avatar with `saveUserAvatar`.
- The maintain targets of the SQL extractor (`selectExtract`, `SaveSelectFile`) and of the locale editor (`LitSav`,
  `LitNew`, `LitDel`, `SetPath`) were public, and need an authenticated user. The SQL extractor only uses the files of its
  folder (`aweFiles`, in the home of the system user). Do not deploy `awe-tools` nor `awe-developer` where they are not
  used.
- A print sent by email only attaches the files it generates: the `PdfNam`, `XlsNam`, `CsvNam`, `DocNam` and `TxtNam`
  parameters of the request are ignored.
- The file manager never leaves `awe.application.filemanager.base-path`, by `..` nor by symbolic links, and does not
  compress the symbolic links. The default base path is still `/`, the whole server, and its `/fm/...` endpoints only
  need an authenticated user: set the base path to the folder the users need, and give the menu option of the file
  manager only to the users that manage it. Restricting the menu option does not close the endpoints.

## Master key {#master-key}

`awe.security.master-key` encrypts the stored data (encrypted parameters and properties) and signs the
[file tokens](#file-access). **Changing its default value is HIGHLY RECOMMENDED**: the default is public, so whoever knows
it can decrypt the stored data, and any signed-in user can forge a file token and download any file that the application
can read. Use your own value:

- **Random, never a word or a phrase**: 48 random bytes (64 characters in Base64).
- **Different in each environment**, and the same in every node of one application.
- **Out of the source code**: give it with an environment variable or a secret manager.

```bash
openssl rand -base64 48
```

The data encrypted with the former key cannot be read with the new one. Generate the new values from their plain text in
the `Encrypt util` screen, with the new key in the `Phrase key` field, and deploy them together with the new key.
