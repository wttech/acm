<p align="center">
<picture>
<source srcset="docs/acm-logo-with-text-white.svg" media="(prefers-color-scheme: dark)">
<img src="docs/acm-logo-with-text-black.svg" alt="AEM Content Manager" height="138">
</picture>
</p>

<p align="center">
<strong>Manage permissions & content updates as code.</strong><br>
AEM Tool · Permissions-as-Code · Content Migration · IDE-like Console
</p>

<p align="center">
<a href="https://github.com/wttech/acm/releases"><img src="https://img.shields.io/github/v/tag/wttech/acm" alt="GitHub tag (latest SemVer)"></a>
<a href="https://github.com/wttech/acm/releases"><img src="https://img.shields.io/github/downloads/wttech/acm/total" alt="GitHub All Releases"></a>
<a href="https://github.com/wttech/acm/actions/workflows/check.yml"><img src="https://github.com/wttech/acm/workflows/Check/badge.svg" alt="Check"></a>
<a href="http://www.apache.org/licenses/"><img src="docs/apache-license-badge.svg" alt="Apache License, Version 2.0, January 2004"></a>
<br>
<sub>Proudly sponsored by:</sub>
<br><br>
<a href="https://enterprisesolutions.wpp.com/" target="_blank">
<picture>
<source srcset="docs/wpp-es-primary-white.svg" media="(prefers-color-scheme: dark)">
<img src="docs/wpp-es-primary-navy.svg" alt="WPP Enterprise Solutions" height="20">
</picture>
</a>
</p>

---

# AEM Content Manager (ACM)

ACM for Adobe Experience Manager (AEM) streamlines workflows and boosts productivity with an intuitive interface and robust features. It automates bulk content and permission changes, making it ideal for content migration and large-scale permission management. ACM offers an IDE-like experience with code completion, auto-import, and on-the-fly compilation.

It works seamlessly across AEM on-premise, AMS, and AEMaaCS environments.

## References

* Talk at AdaptTo 2025 Conference - [Can't we just automate this? Permissions & content updates as-a-code with ACM Tool](https://adapt.to/2025/schedule/cant-we-just-automate-this-permissions-and-content-updates-as-a-code-with-acm-tool) by [Krystian Panek](mailto:krystian.panek@vml.com) &amp; [Tomasz Sobczyk](mailto:tomasz.sobczyk@vml.com)

[![AdaptTo 2025 Video](docs/adaptto-2025-video.jpg)](https://www.youtube.com/watch?v=hGcMWGE7ZiU)

## Screenshots

<img src="docs/screenshot-dashboard.png" width="720" alt="ACM Dashboard">


## Table of Contents

- [AEM Content Manager (ACM)](#aem-content-manager-acm)
  - [References](#references)
  - [Screenshots](#screenshots)
  - [Table of Contents](#table-of-contents)
  - [Key Features](#key-features)
    - [All-in-one Solution](#all-in-one-solution)
    - [New Approach](#new-approach)
    - [Content Management](#content-management)
    - [Permissions Management](#permissions-management)
    - [Data Imports \& Exports](#data-imports--exports)
  - [Installation](#installation)
    - [Package Installation](#package-installation)
    - [Tools Access Configuration](#tools-access-configuration)
      - [Feature Permissions](#feature-permissions)
      - [API Permissions](#api-permissions)
  - [Compatibility](#compatibility)
  - [Documentation](#documentation)
    - [Usage](#usage)
    - [Console](#console)
    - [Content scripts](#content-scripts)
      - [Minimal example](#minimal-example)
      - [Conditions](#conditions)
      - [Inputs example](#inputs-example)
      - [Outputs example](#outputs-example)
      - [Console \& logging](#console--logging)
        - [Simple console output](#simple-console-output)
        - [Timestamped console output](#timestamped-console-output)
        - [Logged console output](#logged-console-output)
      - [ACL example](#acl-example)
      - [Repo example](#repo-example)
      - [Abortable example](#abortable-example)
      - [Script documentation](#script-documentation)
      - [Locking](#locking)
    - [History](#history)
    - [Extension scripts](#extension-scripts)
      - [Example extension script](#example-extension-script)
    - [Snippets](#snippets)
      - [Example snippet](#example-snippet)
    - [Mocks](#mocks)
    - [Notifications](#notifications)
  - [AI and IDE tools](#ai-and-ide-tools)
    - [MCP server](#mcp-server)
    - [VS Code extension](#vs-code-extension)
    - [Agent skill](#agent-skill)
  - [Authors](#authors)
  - [Contributing](#contributing)
  - [License](#license)

## Key Features

### All-in-one Solution

ACM is a comprehensive alternative to tools like APM, AECU, AEM Groovy Console, and AC Tool.
It leverages the Groovy language, which is familiar to most Java developers, eliminating the need to learn custom YAML syntax or languages/grammars. 
Enjoy a single, painless tool setup in AEM (Adobe Experience Manager) projects with no hooks and POM updates.

### New Approach

Experience a different way of using Groovy scripts. 
ACM ensures the instance is healthy before scripts decide when to run: once, periodically, or at an exact date and time. 
Execute scripts in parallel or sequentially, offering unmatched flexibility and control.

### Content Management

Effortlessly migrate pages and components between versions. Ensure content integrity and resolve issues with confidence.

### Permissions Management

Apply JCR permissions dynamically. 
Manage permissions seamlessly during site creation, blueprinting, and for live copies, language copies, and other AEM-specific replication scenarios.

### Data Imports & Exports

Effortlessly integrate data from external sources into the JCR repository, enhancing content management capabilities. 
By simplifying data import implementation, ACM allows developers to focus more on developing better components and presenting data effectively, ensuring a user-friendly experience.

## Installation

### Package Installation

The ready-to-install AEM packages are available on:

- [GitHub releases](https://github.com/wttech/acm/releases).
- [Maven Central](https://central.sonatype.com/search?q=dev.vml.es.acm).

There are two ways to install AEM Content Manager on your AEM (Adobe Experience Manager) instances:

1. **Using the 'all' package:**
    * Recommended for fresh AEM instances.
    * This package will also install Groovy Bundles ([groovy](https://mvnrepository.com/artifact/org.apache.groovy/groovy) and [groovy-templates](https://mvnrepository.com/artifact/org.apache.groovy/groovy-templates)).
2. **Using the 'minimal' package:**
    * Recommended for AEM instances that already contain some dependencies shared with other tools.
    * This package does not include Groovy bundles, which can be provided by other tools like [AEM Easy Content Upgrade](https://github.com/valtech/aem-easy-content-upgrade/releases) (AECU) or [AEM Groovy Console](https://github.com/orbinson/aem-groovy-console/releases).

For AEM On-Premise and AEM Managed Service (AMS) deployments, just install the ACM package using the AEM Package Manager.

:construction: Restart required: Basic ACLs and paths are created via [repo-init](https://sling.apache.org/documentation/bundles/repository-initialization.html) [script](https://github.com/wttech/acm/blob/main/ui.config/src/main/content/jcr_root/apps/acm-config/osgiconfig/config/org.apache.sling.jcr.repoinit.RepositoryInitializer~acmcore.config) after installing the ACM package. A reboot is strongly recommended, as the health checker may block code execution until the restart is complete. :construction:

For AEMaaCS deployments, embed the ACM package as a part of project-specific 'all' package like other vendor packages in the [AEM Project Archetype](https://github.com/adobe/aem-project-archetype/blob/develop/src/main/archetype/all/pom.xml):

Adjust file 'all/pom.xml':

1. Add dependency to [all](https://central.sonatype.com/artifact/dev.vml.es/acm.all) or [min](https://central.sonatype.com/artifact/dev.vml.es/acm.min) package in the *dependencies* section:

    ```xml
    <dependency>
        <groupId>dev.vml.es</groupId>
        <artifactId>acm.all</artifactId>
        <version>${acm.version}</version>
        <type>zip</type>
    </dependency>
    ```

2. Add embedding in *filevault-package-maven-plugin* configuration:

    ```xml
    <embedded>
        <groupId>dev.vml.es</groupId>
        <artifactId>acm.all</artifactId>
        <type>zip</type>
        <target>/apps/${appId}-vendor-packages/application/install</target>
    </embedded>
    ```

    Remember to replace `${acm.version}` and `${appId}` with the actual values.

    Repeat the same for [ui.content.example](https://central.sonatype.com/artifact/dev.vml.es/acm.ui.content.example) package if you want to install demonstrative ACM scripts to get you started quickly.

### Tools Access Configuration

The default settings are defined in the [repo init OSGi config](https://github.com/wttech/acm/blob/main/ui.config/src/main/content/jcr_root/apps/acm-config/osgiconfig/config/org.apache.sling.jcr.repoinit.RepositoryInitializer~acmcore.config), which effectively restrict access to the tool and script execution to administrators only - a recommended practice for production environments.

If you require further customization, you can create your own repo init OSGi config to override or extend the default configuration.

#### Feature Permissions

ACM supports fine-grained permission control through individual features. This allows you to grant specific capabilities to different user groups without providing full access to ACM tool. For a complete list of available features, see the [ACM features directory](https://github.com/wttech/acm/tree/main/ui.apps/src/main/content/jcr_root/apps/acm/feature).

**Example: Create groups for full and limited access:**

```ini
service.ranking=I"100"
scripts=["  
    set ACL for everyone
        deny jcr:read on /apps/cq/core/content/nav/tools/acm
        deny jcr:read on /apps/acm
    end

    create group acm-admins
    set ACL for acm-admins
        allow jcr:read on /apps/cq/core/content/nav/tools/acm
        allow jcr:read on /apps/acm
    end

    create group acm-script-users
    set ACL for acm-script-users
        allow jcr:read on /apps/cq/core/content/nav/tools/acm
        allow jcr:read on /apps/acm/gui
        allow jcr:read on /apps/acm/api

        allow jcr:read on /apps/acm/feature/script/list
        allow jcr:read on /apps/acm/feature/script/view
        allow jcr:read on /apps/acm/feature/execution/view

        allow jcr:read on /conf/acm/settings/script
    end
"]
```

Later on when AEM is running, just assign users to the created groups (`acm-admins` or `acm-script-users`) to grant them the corresponding access.

#### API Permissions

Access to ACM's REST API endpoints is controlled through nodes under `/apps/acm/api`. For a complete list of available endpoints, see the [ACM API directory](https://github.com/wttech/acm/tree/main/ui.apps/src/main/content/jcr_root/apps/acm/api).

**Important:** Code execution requires authorization at three levels: API endpoint, feature, and e.g. script path. Example:

```ini
set ACL for acm-automation-user
    allow jcr:read on /apps/acm/api
    allow jcr:read on /apps/acm/feature
    allow jcr:read on /conf/acm/settings/script
end
```

Stored scripts always run with their content from the repository: the `script/execute` feature allows running the scripts as they are, never other code. Running any code requires `console/execute`.

#### Running without history

Every execution is recorded in the [history](#history), unless the caller asks otherwise (e.g. AI agents iterating on read-only code through the [MCP server](tools/mcp-server/README.md)). That requires the `console/execute/nohistory` feature, which by default only administrators have. To deny it to a group that otherwise has all features:

```ini
set ACL for acm-automation-user
    allow jcr:read on /apps/acm/feature
    deny jcr:read on /apps/acm/feature/console/execute/nohistory
end
```

#### Audit log

Code run through the ACM API is logged by the `dev.vml.es.acm.audit` logger, with the user, executable, mode, status, execution ID and a checksum of the code:

| Level | Logged |
|---|---|
| `INFO` | Runs that leave no execution in the history: run without history, or not queued because `canRun()` returned false or failed. |
| `DEBUG` | Runs recorded in the history, checks before queueing, describing inputs. |
| `TRACE` | Compile checks, which editors and AI agents send on every change. |

So by default only what the history cannot show is logged. Lower the logger level with a Sling logging configuration for a fuller trail; on AEM as a Cloud Service it is available like any other log, e.g. through log forwarding. Compile errors are returned to the caller and logged at `DEBUG` only, not as errors.

## Compatibility

| AEM Content Manager | AEM           | Java      | Groovy  |
| ------------------- | ------------- | --------- | ------- |
| 1.0.0+              | 6.5.0+, cloud | 8, 11, 21 | 4.0.22+ |

Such a wide range of compatibility was designed to allow using the tool as a part of the AEM upgrade process, where different AEM and Java versions are involved.

The tool is compatible with almost all AEM versions, starting from on-premise 6.5.0, including the most recent AEMaaCS (AEM as a Cloud Service) version.
Also has been tested across various Java versions, including 8, 11, and the latest 21.
Groovy version 4.0.22+ is used, which is compatible with all mentioned Java versions.

Note that AEM Content Manager is using Groovy scripts concept. However, it is **not** using [AEM Groovy Console](https://github.com/icfnext/aem-groovy-console). It is done intentionally, because Groovy Console has close dependencies to concrete AEM version.
AEM Content Manager tool is implemented in a AEM version agnostic way, to make it more universal and more fault-tolerant when AEM version is changing.

## Documentation

### Usage

The ACM tool helps developers to implement Groovy scripts in AEM projects.
Groovy code need to at first implemented and tested then persisted in the AEM instance for later deployment.
To achieve that, ACM provides a set of features to help you with the development process.

**Groovy code can be run in three ways:**

1. **Ad-hoc using 'Console'**
   - Code executed in the console is run in the context of the currently logged user to AEM.

2. **Manually executed scripts**
   - Navigate to the 'Scripts' page and select the 'Manual' tab.
   - Code executed here also runs in the context of the current user.

3. **Automatically executed scripts**
   - Navigate to the 'Scripts' page and select the 'Automatic' tab.
   - Code can be scheduled to run once, periodically, or at an exact date and time. Runs in the context of the system user or impersonated user set in the configuration.

**Rules for executing Groovy code:**

- **Context**: Code can leverage any Java code deployed in the AEM instance as OSGi bundles, including project code.
- **Health Checks**: ACM performs health checks to ensure the instance is stable before executing scripts. These checks include:
  - OSGi bundles (with the ability to exclude some to address known issues)
  - OSGi events occurrence indicating temporal instability
  - JCR repository paths presence (e.g., `/content/acme`, `/content/dam/acme`)

### Console

The ACM Console is interactive and offers the following features:

- Execute just-in-time Groovy code.
- Review the output of the code in real-time.
- View compilation errors as you type.
- Access a list of available variables and methods.
- Utilize code completion assistance for OSGi classes, JCR paths, etc.
- Quickly insert code templates using snippets.

<img src="docs/screenshot-console-interactive.png" width="720" alt="ACM Console">

### Content scripts

Content scripts in ACM are Groovy scripts that can be used to automate various tasks in AEM. 
These scripts can be placed in specific locations within the AEM repository to control their execution behavior.

- `/conf/acm/settings/script/automatic/{project}`: Automatically executed scripts on instance boot (usually run once after deployment) or on scheduled intervals defined by `scheduleRun()` method. Specific conditions could be narrowed by `canRun()` method.
- `/conf/acm/settings/script/manual/{project}`: Manually executed scripts (usually with inputs), run under specific circumstances by platform administrators.

#### Minimal example

Below is a minimal example of a Groovy script that prints "Hello World!" to the console.

```groovy
boolean canRun() {
    return conditions.always()
}

void doRun() {
    println "Hello World!"
}
```

The `canRun()` method is used to determine if the script should be executed.
The `doRun()` method contains the actual code to be executed.

Notice that the script on their own decide when to run without a need to specify any additional metadata. In that way the-sky-is-the-limit. You can run the script once, periodically, or at an exact date and time.
There are many built-in, ready-to-use conditions available in the `conditions` [service](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/code/Conditions.java).

#### Conditions

Conditions determine when automatic scripts should execute. The `conditions` [service](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/code/Conditions.java) provides many useful methods:

- `conditions.always()` - Always execute on every trigger. Most commonly used in console and manual scripts where execution is triggered directly by users.
- `conditions.never()` - Never execute. Useful for temporarily disabling scripts.
- `conditions.changed()` - Execute when script content changed or when instance changed after a failure. Automatically retries failed executions after deployments, making it more suitable for production scenarios than `once()`.
- `conditions.contentChanged()` - Execute when script content changed or when never executed before. Does not consider instance state changes.
- `conditions.instanceChanged()` - Execute when instance state changed (OSGi bundle checksums changed or ACM bundle restarted). Useful for detecting deployments or restarts.
- `conditions.retryIfInstanceChanged()` - Execute when instance state changed and previous execution failed. Combines instance change detection with failure retry logic.
- `conditions.once()` - Execute only once, when never executed before. Does not automatically retry after failures. Works well for initialization scripts that should not be repeated.
- `conditions.notSucceeded()` - Execute if previous execution wasn't successful. Retries execution until it succeeds, ignoring script content and instance state changes.
- `conditions.isInstanceAuthor()` / `conditions.isInstancePublish()` - Execute only on specific instance types (author or publish).
- `conditions.isInstanceRunMode("dev")` - Execute only when instance has specific run mode.
- `conditions.isInstanceOnPrem()` - Execute only on on-premise AEM instances.
- `conditions.isInstanceCloud()` - Execute only on cloud-based AEM instances (AEMaaCS).
- `conditions.isInstanceCloudSdk()` - Execute only on AEM Cloud SDK (local development environment).
- `conditions.isInstanceCloudContainer()` - Execute only on AEM Cloud Service containers (non-SDK cloud instances).

**Example usage:**

```groovy
boolean canRun() {
    return conditions.once()
}

void doRun() {
    out.info "Removing deprecated properties from pages..."
    repo.get("/content/acme").query("cq:PageContent", "n.[sling:resourceType] = 'acme/component/page'").forEach { page ->
        page.deleteProperty("deprecatedProperty")
    }
    out.success "Removed deprecated properties successfully."
}
```

For the complete list of available conditions and their behavior, see the [Conditions.java source code](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/code/Conditions.java).

#### Inputs example

Scripts could accept inputs, which are passed to the script when it is executed.

```groovy
void describeRun() {
    inputs.string("name") { value = "John" }
    inputs.string("surname") { value = "Doe" }
}

boolean canRun() {
    return conditions.always()
}

void doRun() {
    println "Hello ${inputs.value('name')} ${inputs.value('surname')}!"
}
```

The `describeRun()` method is used to define the inputs that can be passed to the script.
The `inputs` service is used to define the inputs that can be passed to the script.
When the script is executed, the inputs are passed to the `doRun()` method.

There are many built-in input types to use handling different types of data like string, boolean, number, date, file, etc. Just check `inputs` [service](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/code/Inputs.java) for more details.

<img src="docs/screenshot-content-script-inputs.png" width="720" alt="ACM Content Script Inputs">

Be inspired by reviewing examples like [page thumbnail script](https://github.com/wttech/acm/blob/main/ui.content.example/src/main/content/jcr_root/conf/acm/settings/script/manual/example/ACME-202_page-thumbnail.groovy) which allows user to upload a thumbnail image and set it as a page thumbnail with only a few clicks and a few lines of code.

#### Outputs example

Scripts can generate output files that can be downloaded after execution.

The following example of the content script demonstrates how to generate a CSV report as an output file using the `outputs` [service](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/code/Outputs.java).

There is no limitation on the number of output files that can be generated by a script. Each output file can have its own label, description, and download name. All outputs are persisted in the history, allowing you to review and download them later.

```groovy
boolean canRun() {
    return conditions.always()
}

void doRun() { 
    log.info "Users report generation started"

    def report = outputs.file("report") {
        label = "Report"
        description = "Users report generated as CSV file"
        downloadName = "report.csv"
    }

    def users = [
        [name: "John", surname: "Doe", birth: "1991"],
        [name: "Jane", surname: "Doe", birth: "1995"],
        [name: "Jack", surname: "Smith", birth: "1988"]
    ] 
    for (def user : users) {
        report.out.println("${user.name},${user.surname},${user.birth}")
    }

    log.info "Users report generation ended successfully"
}
```

<img src="docs/screenshot-content-script-outputs.png" width="720" alt="ACM Content Script Outputs">

There is also available text output type, which allows you to generate markdown or any text with syntax highlighting (JSON, XML, YAML, etc.). This may be useful to allow users to quickly open links to e.g. just created pages, copy-paste generated configuration and use it somewhere else.

```groovy
outputs.text("summary") { 
    label = "Summary"
    value = """
    - Total Users: ${totalUsers}
    - Active Users: ${activeUsers}
    - Inactive Users: ${inactiveUsers}
    - Generated At: ${new Date()}
    """.stripIndent().trim()
}

outputs.text("configJson") { 
    label = "Configuration"
    value = '''
    {
        "setting1": true,
        "setting2": "value",
        "setting3": 10
    }
    '''.stripIndent().trim()
    language = "json"
}
```

#### Console & logging

Scripts provide three different ways to write messages to the console and logs, each serving different purposes:

##### Simple console output

Use `println` or `printf` for simple console output without timestamps or log levels. This is useful for quick debugging or generating simple text output.

```groovy
void doRun() {
    println "Simple message without timestamp"
    printf "Formatted: %s = %d\n", "count", 42
}
```

##### Timestamped console output

Use `out.error()`, `out.warn()`, `out.success()`, `out.info()`, `out.debug()` to write messages to the console with timestamps and log levels. These messages appear only in the execution console and are not persisted to AEM logs.

```groovy
void doRun() {
    out.error "Failed to process resource: ${resource.path}"
    out.warn "Resource ${resource.path} is missing required property"
    out.success "Resource ${resource.path} processed successfully"
    out.info "Processing started"
}
```

##### Logged console output

Use `log.error()`, `log.warn()`, `log.info()`, `log.debug()`, `log.trace()` to write messages both to the console and to AEM logs (e.g., error.log). This is recommended for production scripts where you need persistent log records.

```groovy
void doRun() {
    log.info "Doing regular stuff"
    
    try {
        // ... risky logic
        log.info "Doing risky stuff ended"
    } catch (Exception e) {
        log.error "Doing risky stuff failed: ${e.message}", e
    }
}
```

**Best practices:**

- Use `println` / `printf` for quick debugging or simple text generation
- Use `out.*` for console-only feedback during script execution (progress indicators, status updates)
- Use `log.*` for important events that should be persisted in AEM logs (errors, warnings, critical operations)

#### ACL example

The following example of the automatic script demonstrates how to create a user and a group, assign permissions, and add members to the group using the [ACL service](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/acl/Acl.java) (`acl`).

```groovy
def scheduleRun() {
    return schedules.cron("0 10 * ? * * *") // every hour at minute 10
}

boolean canRun() {
    return conditions.always()
}

void doRun() {
    log.info "ACL setup started"

    def acmeService = acl.createUser { id = "acme.service"; systemUser(); skipIfExists() }.tap {
        // purge()
        allow { path = "/content"; permissions = ["jcr:read", "jcr:write"] }
    }
    def johnDoe = acl.createUser { id = "john.doe"; fullName = "John Doe"; password = "ilovekittens"; skipIfExists() }.tap {
        // purge()
        allow { path = "/content", permissions = ["jcr:read"] }
    }
    acl.createGroup { id = "test.group" }.tap {
        // removeAllMembers()
        addMember(acmeService)
        addMember(johnDoe)
    }

    log.info "ACL setup done"
}
```

Operations done by `acl` service are idempotent, so you can run the script multiple times without worrying about duplicates, failures, or other issues.
Logging is very descriptive, allowing you to see what was done and what was skipped.

ACL scripts can be scheduled to run at regular intervals, automatically adapting permissions to the evolving, project-specific structure of your AEM content.

<img src="docs/screenshot-content-script-acl-output.png" width="720" alt="ACM ACL Script Output">

#### Repo example

You can leverage the [repository service](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/repo/Repo.java) (`repo`) to efficiently perform JCR operations such as reading, writing, and deleting nodes with concise, expressive code.
The out-of-the-box AEM API often requires extensive boilerplate code and can behave unpredictably in certain scenarios. The [RepoResource](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/repo/RepoResource.java) API streamlines these operations, making repository programming more enjoyable, concise, and reliable.

The repo service abstracts away the complexity of managing dry-run and auto-commit behaviors—features that are often error-prone and cumbersome to implement manually — ensuring safe, predictable, and streamlined repository operations.

```groovy
void describeRun() {
    inputs.bool("dryRun") { value = true; switcher(); description = "Do not commit changes to the repository" }
    inputs.bool("clean") { value = true; switcher(); description = "Finally delete all created resources" }
}

void doRun() {
    repo.dryRun(inputs.value("dryRun")) {
        log.info "Creating a folder structure in the temporary directory of the repository."
        def dataFolder = repo.get("/tmp/acm/demo/data").ensureFolder()
        for (int i = 0; i < 5; i++) {
            def child = dataFolder.child("child-${i+1}").save(["foo": "bar"])
            child.updateProperty("foo") { v -> v.toUpperCase() }
        }
        log.info "Folder '${dataFolder.path}' has now ${dataFolder.descendants().count()} descendant(s)."

        log.info "Creating a post in the temporary directory of the repository."
        def postFolder = repo.get("/tmp/acm/demo/posts").ensureFolder()
        def post = postFolder.child("hello-world.yml").saveFile("application/x-yaml") { output ->
            formatter.yaml.write(output, [
                    title: "Hello World",
                    description: "This is a sample post.",
                    tags: ["sample", "post"]
            ])
        }
        log.info "Post '${post.path}' has been created at ${post.property("jcr:created", java.time.LocalDateTime)}"

        if (inputs.value("clean")) {
            dataFolder.delete()
            postFolder.delete()
        }
    }
}
```

<img src="docs/screenshot-content-script-repo-output.png" width="720" alt="ACM ACL Repo Output">

#### Abortable example

For long-running scripts that process many nodes, it's important to support graceful abortion. This allows users to stop the script execution without leaving the repository in an inconsistent state.

```groovy
void doRun() {
    repo.queryRaw("SELECT * FROM [nt:base] WHERE ISDESCENDANTNODE('/content/acme/us/en')").forEach { resource ->
        // Safe point
        context.checkAborted()
        
        // Process resource
        // TODO resource.save() etc.
    }
}
```

Alternatively, you can use `context.isAborted()` for manual control:

```groovy
void doRun() {
    def assets = repo.queryRaw("SELECT * FROM [dam:Asset] WHERE ISDESCENDANTNODE('/content/dam')").iterator()
    for (asset in assets) {
        if (context.isAborted()) {
            // Do clean when aborted
            break
        }
    }
    // Still remember to propagate abort status
    context.checkAborted()
}
```

#### Script documentation

Scripts can include metadata and documentation using block comments with YAML frontmatter. This metadata is displayed in the ACM UI to help users understand the script's purpose and configuration.

**Prerequisites:**
- Use regular block comments `/* */` (not JavaDoc `/** */`)
- Place the comment at the top of the file OR after import/package statements
- Must be followed by a blank line to separate from code

**Example with metadata:**

```groovy
/*
---
version: '1.0'
author: john.doe@acme.com
schedule: Every hour at 10 minutes past the hour
category: security
tags: ['content', 'migration', 'security']
---
Creates content author groups for each tenant-country-language combination.

The groups are named in the format: `{tenant}-{country}-{language}-content-authors`.
Each group is granted read, write, and replicate permissions on the corresponding content and DAM paths.

\```mermaid
---
config:
  look: handDrawn
  theme: base
---
graph LR
    A[Scan Tenants] --> B[Find Countries]
    B --> C[Find Languages]
    C --> D[Create Author Groups]
    D --> E[Grant Permissions]
\```
*/

boolean canRun() {
    return conditions.changed()
}

void doRun() {
    // implementation
}
```

> **Note:** In actual Groovy scripts, use regular triple backticks for Mermaid blocks without escaping. The backslashes above are only needed for README rendering.

**Metadata and visual features:**

Any custom fields can be defined in the YAML frontmatter. Common examples include:
- `version` - Script version number
- `author` - Script author email  
- `schedule` - Human-readable schedule description
- `category` - Script category for organization
- `tags` - Array of tags, rendered as neutral badges in the UI for easy categorization

Additional visual features:
- **Markdown formatting** ([GitHub Flavored Markdown](https://github.github.com/gfm/)) is supported throughout all the metadata custom fields and description.
- **Mermaid diagrams** can be embedded to visualize script logic (supports [Mermaid syntax](https://mermaid.js.org/intro/syntax-reference.html))

For complete examples, see the [example scripts directory](ui.content.example/src/main/content/jcr_root/conf/acm/settings/script/manual/example).

<img src="docs/screenshot-metadata.png" width="720" alt="ACM Script Metadata">

#### Locking

While a script runs, ACM holds a repository lock scoped to that script, so the same script cannot run twice at the same time (e.g. a scheduled run starting before the previous one finished, two cluster nodes firing together, or the script triggered manually twice). A second attempt while the lock is held ends with the `LOCKED` status instead of running the code again.

To avoid a lock being held forever when an instance is killed abruptly (e.g. pod recycling, `kill -9`, a crash) — leaving a *stale lock* that would block every future run — the lock carries an expiration time. Once it expires, the next run recreates it and proceeds normally. The default expiration comes from the global `Lock Timeout` OSGi configuration of the *Code Executor* (24 hours).

A single global value rarely fits every script, so it can be overridden per script by setting `context.lockTimeout` in `describeRun()`. This is handy when:

- **The script runs longer than the global default** — the timeout must always exceed the maximum expected execution time, otherwise the lock could expire mid-run and let a second run start concurrently. Long-running migrations or reports should raise it.
- **The script is short and should recover fast** — lowering it means a stale lock left by a crash is cleared sooner, so the script becomes runnable again quickly.
- **Expiration should be disabled entirely** — for a critical singleton where accidental concurrency is worse than a stuck lock, set `0` or a negative value (the lock then only clears on a normal finish or a manual reset).

```groovy
import java.time.Duration

void describeRun() {
    context.lockTimeout = "2h"                 // human-readable: 'ms', 's', 'm', 'h', 'd' (e.g. '2h30m', '500ms')
    // context.lockTimeout = "PT2H30M"         // ISO-8601 duration
    // context.lockTimeout = Duration.ofHours(2)
    // context.lockTimeout = 7_200_000         // milliseconds (0 or negative disables lock expiration)
}

boolean canRun() {
    return conditions.always()
}

void doRun() {
    // long-running work protected by the extended lock timeout
}
```

The effective timeout is resolved by precedence: value set in the script's `describeRun()` → value set by an extension's `prepareRun()` → global OSGi `Lock Timeout` configuration.

#### Instance shutdown safety

**Experimental.** During a rolling deployment (e.g. pods replaced on AEM as a Cloud Service), the old instance stays the cluster leader until it stops. A boot may then start automatic scripts on an instance that is about to stop, and a script cut by the shutdown waits for the next deployment. The OSGi configuration *AEM Content Manager - Instance Shutdown Safety (experimental)* (`dev.vml.es.acm.core.instance.shutdown.ShutdownSafety`) is off by default. `enabled` only logs what ACM would do (`(log only)` lines); `enforced`, together with `enabled`, makes ACM act.

Example file `dev.vml.es.acm.core.instance.shutdown.ShutdownSafety.cfg.json` for AEM as a Cloud Service, where the defaults fit:

```json
{
  "enabled": true,
  "enforced": true
}
```

<details>
<summary>How it works</summary>

- `enabled` detects these situations and only logs what ACM would do. The log lines contain `(log only)`. Use it first to check the detection on your environment. On start, ACM logs `Instance shutdown safety is enabled (log only)` or `Instance shutdown safety is enforced` with the settings in use.
- `enforced`, together with `enabled`, makes ACM act:
  - **Boot waits on a stopping instance.** A boot waits while one of these signals is present:
    - The file `shutdownMarkerFile` exists (default `/var/run/aem/shutdown`). AEM as a Cloud Service creates it before an instance stops. This is the main signal.
    - An AEM health check tagged with one of `healthCheckTags` (default `systemhealth`) is `CRITICAL`. This is a backup: on AEM as a Cloud Service these checks turn `CRITICAL` up to 15 seconds after the marker file appears.
    - The health check service was available and is gone, as when ACM or the health check bundle stops.

    ACM checks the signals twice:
    - Before the boot starts. The existing cron schedules stay in place while it waits.
    - Again after the scheduler's own health wait, because that wait can take minutes and the instance may start to stop in that time. The cron schedules are already removed then, and the next boot sets them again.

    In log only mode, the `would wait (log only)` line can therefore appear twice for one boot. Each wait lasts as long as the scheduler's health check retries for the boot allow. When the retries run out, the boot is skipped.

    Good to know:
    - The health checks are also `CRITICAL` for about 15 to 30 seconds while an instance starts. A boot may then wait a few retries and go on.
    - The health check signal has no effect where the Felix Health Check API is missing (classic AEM 6.5) or no health check has one of the tags (AEM 6.5 LTS has none tagged `systemhealth`). Set `healthCheckTags` to tags used on your instance.
    - The boot does not wait when the marker file cannot be checked, when no health check service was ever available, or for health check statuses other than `CRITICAL`.
  - **Boot after the leader left.** When the leader leaves the cluster, as the old leader does during a rolling deployment, the new leader boots automatic scripts again. Every instance logs which instances left and why it boots or does nothing.
    - Sling runs the boot and script jobs of ACM on the leader while ACM is active there. While the leader stops, Sling sends them to another instance for a short time. So a running script is usually cut on an instance that leaves the cluster as leader.
    - When another instance leaves, nothing happens. A script cut there waits for the next boot of any kind and, while its lock is still there, for that lock to expire. A boot on an instance that still remembers the script as booted does not run it again.
    - When the new leader is not ready yet, it skips this boot. When ACM on the new leader is already stopped, nothing boots there. The boot comes when that instance leaves as leader.
    - It waits `leaderLeftBootDelay` first (default 30 seconds, at most 2 minutes), or the scheduler's `bootDelay` when that is longer. In that time Sling moves the queued jobs of the instance that left.
    - Each script's `canRun()` decides if it runs again. A script using `conditions.always()` runs on this boot as well.
  - **Boot after a lock expired.** When a boot skips a script because it is locked, the instance that ran that boot plans another boot for when the lock expires, plus the scheduler's `bootDelay`. It does not plan it when another boot is already planned.
    - A script that is still running is not queued again.
    - A script cut by a stopped instance waits at most for its lock timeout: the executor's `lockTimeout`, unless the script sets its own. A lock without an expiry time plans no such boot. Keep the timeout longer than the longest run of the script: after the lock expired, only the run's job in the execution queue keeps the script from starting again.
    - Any other boot replaces a boot that waits for a lock to expire. When that boot is skipped or gives up on an unhealthy instance, the next boot of any kind runs the script.

</details>

### History

All code executions are logged in the history. You can see the status of each execution, including whether it was successful or failed. The history also provides detailed logs for each execution, including any errors that occurred.
Original code is stored in the history, so you can always refer back to it if needed.
Complete output as well as input values are also included to achieve full traceability.

The UI only clears the whole history at once. To let an external tool re-trigger a specific automatic script (e.g. for retests against `conditions.once()`/`conditions.changed()`), trigger the `HISTORY_CLEAR` event with an `executableId` (e.g. `POST /apps/acm/api/event.json?name=HISTORY_CLEAR&executableId=...`) with the `maintenance/manage` feature permission. Like the full clear, this is replicated to every instance, not just the one handling the request, and removes only the executions matching that executable ID.

<img src="docs/screenshot-history.png" width="720" alt="ACM History - Executions">
<img src="docs/screenshot-history-execution-code.png" width="720" alt="ACM History - Execution Code">
<img src="docs/screenshot-history-execution-output.png" width="720" alt="ACM History - Execution Output">

### Extension scripts

To add own code binding or hook into execution process, you can create your own extension Groovy scripts and place them at path like `/conf/acm/settings/script/extension/acme/main.groovy`.

#### Example extension script

```groovy
import dev.vml.es.acm.core.code.ExecutionContext
import dev.vml.es.acm.core.code.Execution

void prepareRun(ExecutionContext executionContext) {
    executionContext.variable("acme", new AcmeFacade())
}

void completeRun(Execution execution) {
    if (execution.status.name() == 'FAILED') {
        log.error "Something nasty happened with '${execution.executable.id}'!"
        // TODO send notification on Slack, MS Teams, etc using HTTP client / WebAPI
    }
}

class AcmeFacade {
    def now() {
        return new Date()
    }
}
```

### Snippets

ACM provides a set of snippets that can be used to quickly insert code templates into your scripts. 
Despite out-of-the-box snippets, you can create your own snippets and share them with your team.

Just create a YAML files in the `/conf/acm/settings/snippet/available/{project}` folder and add your code there.

#### Example snippet

Note that snippets could contain placeholders, which are replaced with actual values when the snippet is inserted into the script.
Also, snippet documentation could use [GitHub Flavored Markdown](https://github.github.com/gfm/) syntax, which is later rendered in the UI. As a consequence, you can use HTML tags as well, provide links, images, etc.

Let's assume a snippet located at path `/conf/acm/settings/snippet/available/acme/hello.yml` with the following content:

```yaml
group: Acme
name: acme_hello
content: |
  println "Hello ${1:message} in ACME project!" }
documentation: |
  Prints a greeting message in the ACME project.
```

<img src="docs/screenshot-snippets.png" width="720" alt="ACM Snippets">

### Mocks

ACM has incorporated the [AEM Stubs tool](https://github.com/wttech/aem-stubs), which allows you to create mock HTTP responses for testing purposes also via Groovy Scripts.
This feature is disabled by default, but you can enable it in the [OSGi configuration](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/mock/MockHttpFilter.java).

<img src="docs/screenshot-scripts-mock-tab.png" width="720" alt="ACM Mocks - List">
<img src="docs/screenshot-scripts-mock-code.png" width="720" alt="ACM Mocks - Code">

### Notifications

ACM offers a flexible notification service supporting multiple channels, including Slack and Microsoft Teams, with no additional coding required.

To receive notifications about automatic code executions, simply configure a notifier with a unique ID (`acm`) in the OSGi configuration.

For Slack integration, create a file at *ui.config/src/main/content/jcr_root/apps/{project}/osgiconfig/config/dev.vml.es.acm.core.notification.slack.SlackFactory.config* with the following content:

```ini
enabled=B"true"
id="acm"
webhookUrl="https://hooks.slack.com/services/XXXXXXXXX/YYYYYYYYYYY/ZZZZZZZZZZZZZZZZZZZZZZZZ"
timeoutMillis=I"5000"
```
To customize notifications triggered by the [executor service](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/code/Executor.java#L32), use its OSGi configuration. This allows you to control which script executions should trigger notifications and which should be excluded, providing fine-grained management over notification behavior.

The notification service is a general-purpose feature that can be used for any kind of messaging, not just notifications related to ACM code execution. You can also define multiple notifiers with different IDs to target various channels or teams. In your Groovy scripts or project-specific OSGi bundles, use the `notifier` [service](https://github.com/wttech/acm/blob/main/core/src/main/java/dev/vml/es/acm/core/notification/NotificationManager.java) to send messages to a specific notifier or the default one:

```groovy
notifier.sendMessageTo("acme", "ACME Project Notifications", "An important event occurred.")
notifier.sendMessage("ACME Project Notifications", "Let's start the day with a coffee!") // uses the 'default' notifier
```

## AI and IDE tools

ACM comes with [tools](tools/README.md) that bring script development into your editor and AI agent. They are versioned and released separately from ACM.

### MCP server

The [ACM MCP server](tools/mcp-server/README.md) connects AI agents such as Claude Code, Claude Desktop, VS Code (Copilot), Cursor and Devin to ACM through the [Model Context Protocol](https://modelcontextprotocol.io). An agent can validate and run Groovy scripts, follow executions, and read history, console output and stored scripts, all as the user whose credentials you configure. It also gives the agent the [ACM scripting skill](#agent-skill).

It runs as `npx -y @wppes/acm-mcp-server` (stdio) and is configured with environment variables. The simplest setup is to ask your agent to register it; the [MCP server documentation](tools/mcp-server/README.md#2-register-the-server-with-your-agent) has a ready-to-use prompt, authentication options and security recommendations.

### VS Code extension

The [ACM extension for VS Code](tools/vscode-extension/README.md) (preview, `wppes.acm` on the VS Code Marketplace and Open VSX) runs scripts on your AEM instances from the editor, with inputs, live console output, compile errors on save, code completion and docs for the ACM script API, documented script templates, and views of executions and stored scripts. It bundles the MCP server for the active instance and the [ACM scripting skill](#agent-skill), so Copilot agent mode works with ACM without any setup. A local AEM SDK at `http://localhost:4502` works out of the box.

### Agent skill

The [ACM Groovy scripting skill](tools/skills/acm-groovy-script/SKILL.md) teaches AI agents to write correct and safe ACM scripts: script types, dry runs, abortable loops, logging, and a complete [API reference](tools/skills/acm-groovy-script/references/api.md) generated from the ACM source code. The MCP server and the VS Code extension include it. For other agents, copy the [skill folder](tools/skills/acm-groovy-script) into your project's `.github/skills/`, `.claude/skills/` or `.agents/skills/` directory, or into `~/.claude/skills/` to use it everywhere.

## Authors

- Founder, owner, and maintainer: [Krystian Panek](mailto:krystian.panek@vml.com)
- Consultancy, tests: [Tomasz Sobczyk](mailto:tomasz.sobczyk@vml.com), [Jakub Przybytek](mailto:jakub.przybytek@vml.com)
- Developers: [Mariusz Pacyga](mailto:mariusz.pacyga@vml.com), [Dominik Przybył](mailto:dominik.przybyl@vml.com), [Kamil Orwat](mailto:kamil.orwat@vml.com)
- Contributors: [&lt;see all&gt;](https://github.com/wttech/aemc/graphs/contributors)

## Contributing

Issues reported or pull requests created will be very appreciated.

1. Fork plugin source code using a dedicated GitHub button.
2. Do code changes on a feature branch created from *main* branch.
3. Create a pull request with a base of *main* branch.

See [DEVELOPMENT.md](DEVELOPMENT.md) for building, running locally and releasing.

## License

**AEM Content Manager** is licensed under the [Apache License, Version 2.0 (the "License")](https://www.apache.org/licenses/LICENSE-2.0.txt). It is provided "as is", without warranty of any kind; use it at your own risk (see sections 7 and 8 of the License).
