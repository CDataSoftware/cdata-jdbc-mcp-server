# cdata-jdbc-mcp-server (read-only)
Our generic Model Context Protocol (MCP) Server for CData JDBC Drivers (read-only)

❗**Note:** This project builds a read-only MCP server. For full read, write, update, delete, and action capabilities across hundreds of sources — plus remote MCP access, semantic context, and enterprise governance (SSO, RBAC, audit trails) — check out [CData Connect AI](https://www.cdata.com/ai/).

## Purpose
We created this read-only MCP Server to allow LLMs (like Claude Desktop) to query live data from hundreds of sources ([listed below](#supported-sources)) supported by [CData JDBC Drivers](https://www.cdata.com/jdbc).

CData JDBC Drivers connect to SaaS apps, NoSQL stores, and APIs by exposing them as relational SQL models.

This server wraps those drivers and makes their data available through a simple MCP interface, so LLMs can retrieve live information by asking natural language questions — no SQL required.

## Setup Guide
In the guide below, `{data source}` refers to the back-end data source (e.g. Salesforce). For code snippets and commands, Salesforce is used as an example, but the patterns apply to any of our JDBC Drivers.
1. Clone the repository:
      ```bash
      git clone https://github.com/cdatasoftware/cdata-jdbc-mcp-server.git
      cd cdata-jdbc-mcp-server
      ```
2. Build the server:
      ```bash
      mvn clean install
      ``` 
      This creates the JAR file: CDataMCP-jar-with-dependencies.jar
3. Download and install a CData JDBC Driver: [https://www.cdata.com/jdbc](https://www.cdata.com/jdbc)
4. License the CData JDBC Driver (Salesforce as an example):
    * Navigate to the `lib` folder in the installation directory, typically:
        * (Windows) `C:\Program Files\CData\CData JDBC Driver for {data source}\`
        * (Mac/Linux) `/Applications/CData JDBC Driver for {data source}/`
    * Run the command `java -jar cdata.jdbc.salesforce.jar --license`
    * Enter your name, email, and "TRIAL" (or your license key).
5. Configure your connection to the data source (Salesforce as an example):
    * Run the command `java -jar cdata.jdbc.salesforce.jar` to open the Connection String utility.
      
      <img src="https://github.com/user-attachments/assets/a5b5237b-79c1-472c-8c2f-3f9eb1ac9627" title="CData JDBC Driver Connection String utility (Salesforce is shown)." width=384px />
    * Configure the connection string and click "Test Connection"
      > **Note:** If the data source uses OAuth, you will need to authenticate in your browser.
    * Once successful, copy the connection string for use later.
6. Create a `.prp` file for your JDBC connection (e.g. `Salesforce.prp`) using the following properties and format:
    * **Prefix** - a prefix to be used for the tools exposed
    * **DriverPath** - the full path to the JAR file for your JDBC driver
    * **DriverClass** - the name of the JDBC Driver Class (e.g. cdata.jdbc.salesforce.SalesforceDriver)
    * **JdbcUrl** - the JDBC connection string to use with the CData JDBC Driver to connect to your data (copied from above)
    * **Tables** - leave blank to access all data, otherwise you can explicitly declare the tables you wish to create access for
    * **ServerName** *(optional)* - a name for your server; defaults to the `Prefix` value if omitted
    * **ServerVersion** *(optional)* - a version for your server; defaults to `1.0` if omitted
      ```env
      Prefix=salesforce
      DriverPath=PATH\TO\cdata.jdbc.salesforce.jar
      DriverClass=cdata.jdbc.salesforce.SalesforceDriver
      JdbcUrl=jdbc:salesforce:InitiateOAuth=GETANDREFRESH;
      Tables=
      ```

## Using the Server with an MCP Client
Because the server runs locally over `stdio`, it works with any desktop MCP client that launches local servers — Claude Desktop, Cursor, Windsurf, Cline, VS Code, and others. In every case you point the client at your `java` executable and pass the assembled JAR and your `.prp` file as arguments.

### 1. Add the server to your client's config
Most clients use the same `mcpServers` schema. Add the entry below to your client's MCP config file (see [config file locations](#2-config-file-locations) for where each client keeps it). If the file already exists, add this entry alongside any existing servers.

**Windows**
```json
{
  "mcpServers": {
    "salesforce": {
      "command": "PATH\\TO\\java.exe",
      "args": [
        "-jar",
        "PATH\\TO\\CDataMCP-jar-with-dependencies.jar",
        "PATH\\TO\\Salesforce.prp"
      ]
    }
  }
}
```

**Linux/Mac**
```json
{
  "mcpServers": {
    "salesforce": {
      "command": "/PATH/TO/java",
      "args": [
        "-jar",
        "/PATH/TO/CDataMCP-jar-with-dependencies.jar",
        "/PATH/TO/Salesforce.prp"
      ]
    }
  }
}
```

> **VS Code** uses a slightly different schema — a top-level `servers` object with an explicit `"type": "stdio"` — instead of `mcpServers`:
> ```json
> {
>   "servers": {
>     "salesforce": {
>       "type": "stdio",
>       "command": "/PATH/TO/java",
>       "args": [
>         "-jar",
>         "/PATH/TO/CDataMCP-jar-with-dependencies.jar",
>         "/PATH/TO/Salesforce.prp"
>       ]
>     }
>   }
> }
> ```

### 2. Config file locations
| Client | Config file | Schema |
|--------|-------------|--------|
| **Claude Desktop** | Windows: `%APPDATA%\Claude\claude_desktop_config.json`<br>Mac: `~/Library/Application Support/Claude/claude_desktop_config.json` | `mcpServers` |
| **Cursor** | Global: `~/.cursor/mcp.json`<br>Project: `.cursor/mcp.json` | `mcpServers` |
| **Windsurf** | `~/.codeium/windsurf/mcp_config.json` | `mcpServers` |
| **Cline** | Open the Cline panel → **MCP Servers** icon → **Configure** → **Configure MCP Servers** (edits `cline_mcp_settings.json`) | `mcpServers` |
| **VS Code** | Workspace: `.vscode/mcp.json`<br>User: run the **MCP: Open User Configuration** command | `servers` (see note above) |

### 3. Run or refresh your client
Start the client, or reload/refresh it if it was already running, so it picks up the new server.

> **Note:** Some clients (e.g. Claude Desktop) must be fully quit and re-opened — not just closed to the tray — before the MCP server appears. On Windows use the Task Manager; on Mac use the Activity Monitor.

## Running the Server
1. Run the following command to run the MCP Server on its own:
      ```bash
      java -jar /PATH/TO/CDataMCP-jar-with-dependencies.jar /PATH/TO/Salesforce.prp
      ```
> **Note:** The server uses `stdio` so can only be used with clients that run on the same machine as the server.

## Usage Details
Once the MCP Server is configured, the AI client will be able to use the built-in tools to read the underlying data (this server is read-only). In general, you do not need to call the tools explicitly. Simply ask the client to answer questions about the underlying data system. For example:
* "What is the correlation between my closed won opportunities and the account industry?"
* "How many open tickets do I have in the SUPPORT project?"
* "Can you tell me what calendar events I have today?"

The list of tools available and their descriptions follow:
### Tools & Descriptions
In the definitions below, `{servername}` refers to the name of the MCP Server in the config file (e.g. `salesforce` above).
* `{servername}_get_tables` - Retrieves a list of tables available in the data source. Use the `{servername}_get_columns` tool to list available columns on a table. The output of the tool will be returned in CSV format, with the first line containing column headers.
* `{servername}_get_columns` - Retrieves a list of columns for a table. Use the `{servername}_get_tables` tool to get a list of available tables. The output of the tool will be returned in CSV format, with the first line containing column headers.
* `{servername}_run_query` - Execute a SQL SELECT query

## JSON-RPC Request Examples
If you are scripting out the requests sent to the MCP Server instead of using an AI Client (e.g. Claude), then you can refer to the JSON payload examples below – following the JSON-RPC 2.0 specification - when calling the available tools. 

#### {servername}_get_tables
```json
{
    "jsonrpc": "2.0",
    "id": 1,
    "method": "tools/call",
    "params": {
        "name": "salesforce_get_tables",
        "arguments": {}
    }
}
```

#### {servername}_get_columns
```json
{
    "jsonrpc": "2.0",
    "id": 2,
    "method": "tools/call",
    "params": {
        "name": "salesforce_get_columns",
        "arguments": {
            "table":  "Account"
        }
    }
}
```

#### {servername}_run_query
```json
{
    "jsonrpc": "2.0",
    "id": 3,
    "method": "tools/call",
    "params": {
        "name": "salesforce_run_query",
        "arguments": {
            "sql":  "SELECT * FROM [Account] WHERE [IsDeleted] = true"
        }
    }
}
```

## Troubleshooting
1. If you cannot see your CData MCP Server in your client, be sure that you have fully quit and re-opened it. Some clients (e.g. Claude Desktop) keep running in the background — on Windows use the Task Manager, on Mac use the Activity Monitor to confirm the process has exited.
2. If your client is unable to retrieve data, be sure that you have configured your connection properly. Use the Connection String builder to create the connection string (see above) and copy the connection string into the property (.prp) file.
3. If you are having trouble connecting to your data source, contact the [CData Support Team](https://www.cdata.com/support/submit.aspx).
4. If you are having trouble using the MCP server, or have any other feedback, join the [CData Community](https://community.cdata.com).

## License
This MCP server is licensed under the MIT License. This means you are free to use, modify, and distribute the software, subject to the terms and conditions of the MIT License. For more details, please see the [LICENSE](./LICENSE) file in the project repository.

## Supported Sources
<table>
<tr><td>Accelo</td><td>Access</td><td>Act CRM</td><td>Act-On</td></tr>
<tr><td>Active Directory</td><td>ActiveCampaign</td><td>Acumatica</td><td>Adobe Analytics</td></tr>
<tr><td>Adobe Commerce</td><td>Adobe Experience Manager</td><td>Adobe Target</td><td>ADP</td></tr>
<tr><td>AdRoll</td><td>AfterShip</td><td>AgileCRM</td><td>Aha!</td></tr>
<tr><td>Aircall</td><td>Airtable</td><td>AlloyDB</td><td>Amazon Athena</td></tr>
<tr><td>Amazon DynamoDB</td><td>Amazon Marketplace</td><td>Amazon S3</td><td>Amplitude</td></tr>
<tr><td>Anaplan</td><td>Apache Doris</td><td>Apify</td><td>Apollo</td></tr>
<tr><td>Asana</td><td>Attio</td><td>Auth0</td><td>Authorize.Net</td></tr>
<tr><td>Autopilot</td><td>Avalara AvaTax</td><td>Avaza</td><td>Avro</td></tr>
<tr><td>Aweber</td><td>Azure Analysis Services</td><td>Azure Data Catalog</td><td>Azure Data Lake Storage</td></tr>
<tr><td>Azure DevOps</td><td>Azure Synapse</td><td>Azure Table</td><td>BambooHR</td></tr>
<tr><td>Bannerbear</td><td>Basecamp</td><td>Beeminder</td><td>BenchmarkEmail</td></tr>
<tr><td>BigCommerce</td><td>BigQuery</td><td>Billsby</td><td>Bitbucket</td></tr>
<tr><td>Bitly</td><td>Blackbaud FE NXT</td><td>Box</td><td>Brex</td></tr>
<tr><td>Bright Data</td><td>Browserless</td><td>Bugsnag</td><td>Bullhorn CRM</td></tr>
<tr><td>Calendly</td><td>Campaigner</td><td>CampaignMonitor</td><td>CapsuleCRM</td></tr>
<tr><td>Cassandra</td><td>Certinia</td><td>Chargebee</td><td>ChargeOver</td></tr>
<tr><td>ChartMogul</td><td>CircleCI</td><td>Clari</td><td>ClickTime</td></tr>
<tr><td>ClickUp</td><td>Clio</td><td>Clockify</td><td>Close</td></tr>
<tr><td>Cloudant</td><td>CloudConvert</td><td>Cloudflare</td><td>CockroachDB</td></tr>
<tr><td>Coda</td><td>Codat</td><td>Cohere</td><td>Coinbase</td></tr>
<tr><td>Confluence</td><td>ConstantContact</td><td>Contentful</td><td>ConvertAPI</td></tr>
<tr><td>ConvertKit</td><td>Copper</td><td>Cosmos DB</td><td>Couchbase</td></tr>
<tr><td>CouchDB</td><td>CSV</td><td>Customer.io</td><td>Cvent</td></tr>
<tr><td>Databricks</td><td>Datadog</td><td>DB2</td><td>Deel</td></tr>
<tr><td>Delighted</td><td>Demio</td><td>Discord</td><td>Discourse</td></tr>
<tr><td>DocuSign</td><td>Dotmailer</td><td>Drift</td><td>Drip</td></tr>
<tr><td>Dropbox</td><td>Dynamics 365</td><td>Dynamics 365 Business Central</td><td>Dynamics CRM</td></tr>
<tr><td>Dynamics NAV</td><td>eBay</td><td>eBay Analytics</td><td>Egnyte</td></tr>
<tr><td>Elasticsearch</td><td>ElevenLabs</td><td>Elorus</td><td>Email</td></tr>
<tr><td>EmailOctopus</td><td>EnterpriseDB</td><td>Epicor Kinetic</td><td>Eventbrite</td></tr>
<tr><td>Everhour</td><td>Exa</td><td>Exact Online</td><td>Excel</td></tr>
<tr><td>Excel Online</td><td>Facebook</td><td>Facebook Ads</td><td>Factorial</td></tr>
<tr><td>FHIR</td><td>Figshare</td><td>Float</td><td>Flowlu</td></tr>
<tr><td>FormSite</td><td>Foursquare</td><td>FreeAgent</td><td>FreshBooks</td></tr>
<tr><td>Freshdesk</td><td>Freshsales</td><td>Freshservice</td><td>Freshteam</td></tr>
<tr><td>Front</td><td>FTP</td><td>GetResponse</td><td>GitHub</td></tr>
<tr><td>GitLab</td><td>Gmail</td><td>Gong</td><td>Google Ad Manager</td></tr>
<tr><td>Google Ads</td><td>Google Analytics</td><td>Google Calendar</td><td>Google Campaign Manager 360</td></tr>
<tr><td>Google Cloud Storage</td><td>Google Contacts</td><td>Google Directory</td><td>Google Drive</td></tr>
<tr><td>Google Forms</td><td>Google Search</td><td>Google Sheets</td><td>Google Spanner</td></tr>
<tr><td>Google Tasks</td><td>Google Translate</td><td>Gorgias</td><td>Grafana</td></tr>
<tr><td>GraphQL</td><td>Greenhouse</td><td>Greenplum</td><td>Gumroad</td></tr>
<tr><td>Guru</td><td>Hacker News</td><td>Harvest</td><td>HBase</td></tr>
<tr><td>HCL Domino</td><td>HDFS</td><td>HelloSign</td><td>Helpscout</td></tr>
<tr><td>Highrise</td><td>Hive</td><td>HubDB</td><td>HubSpot</td></tr>
<tr><td>Hubstaff</td><td>Hugging Face</td><td>Humanity</td><td>IBM Cloud Object Storage</td></tr>
<tr><td>IBM Informix</td><td>iContact</td><td>Impala</td><td>Insightly</td></tr>
<tr><td>Instagram</td><td>Instantly</td><td>Intercom</td><td>Invoiced</td></tr>
<tr><td>JDBC-ODBC Bridge</td><td>Jira</td><td>Jira Assets</td><td>JobNimbus</td></tr>
<tr><td>Jodoo</td><td>JotForm</td><td>JSON</td><td>Jumpseller</td></tr>
<tr><td>Kafka</td><td>Keap</td><td>Kintone</td><td>Klaviyo</td></tr>
<tr><td>Klipfolio</td><td>Lakebase</td><td>Landbot</td><td>LaunchDarkly</td></tr>
<tr><td>LDAP</td><td>LeadDesk</td><td>LightSpeedRetail</td><td>LinkedIn</td></tr>
<tr><td>LinkedIn Ads</td><td>LionDesk</td><td>MailChimp</td><td>MailerLite</td></tr>
<tr><td>MailerSend</td><td>Mailgun</td><td>Mailjet</td><td>MariaDB</td></tr>
<tr><td>Marketo</td><td>MarkLogic</td><td>MessageBird</td><td>Microsoft Ads</td></tr>
<tr><td>Microsoft Dataverse</td><td>Microsoft Entra ID</td><td>Microsoft Exchange</td><td>Microsoft OneDrive</td></tr>
<tr><td>Microsoft Planner</td><td>Microsoft Teams</td><td>Miro</td><td>Missive</td></tr>
<tr><td>Mistral AI</td><td>Mixpanel</td><td>Mocean</td><td>Mode</td></tr>
<tr><td>Monday.com</td><td>MongoDB</td><td>Moosend</td><td>Mouseflow</td></tr>
<tr><td>MYOB AccountRight</td><td>MySQL</td><td>NASA</td><td>nCino</td></tr>
<tr><td>Neo4J</td><td>Nethunt</td><td>NetSuite</td><td>Notion</td></tr>
<tr><td>Nuclia</td><td>OData</td><td>Odoo</td><td>Office 365</td></tr>
<tr><td>Okta</td><td>Omnisend</td><td>OneNote</td><td>OnePageCrm</td></tr>
<tr><td>Onfleet</td><td>Ontraport</td><td>OpenWeatherMap</td><td>Opsgenie</td></tr>
<tr><td>Optimizely</td><td>Oracle</td><td>Oracle Eloqua</td><td>Oracle Eloqua Reporting</td></tr>
<tr><td>Oracle Financials Cloud</td><td>Oracle HCM Cloud</td><td>Oracle Sales</td><td>Oracle SCM</td></tr>
<tr><td>Oracle Service Cloud</td><td>Outlook</td><td>Outreach.io</td><td>PabblySubscriptions</td></tr>
<tr><td>Paddle</td><td>PagerDuty</td><td>Parallel</td><td>Parquet</td></tr>
<tr><td>Paylocity</td><td>Paymo</td><td>PayPal</td><td>PDFMonkey</td></tr>
<tr><td>Perigon</td><td>Perplexity</td><td>PhantomBuster</td><td>Phoenix</td></tr>
<tr><td>Pinecone</td><td>Pingdom</td><td>PingOne</td><td>Pinterest</td></tr>
<tr><td>Pipedrive</td><td>Pipeline CRM</td><td>Pipeliner CRM</td><td>PivotalTracker</td></tr>
<tr><td>Placid</td><td>Planio</td><td>PolarTeamPro</td><td>PostgreSQL</td></tr>
<tr><td>Postmark</td><td>Power BI XMLA</td><td>Presto</td><td>Printful</td></tr>
<tr><td>Printify</td><td>Procore</td><td>Productboard</td><td>Pushbullet</td></tr>
<tr><td>Quaderno</td><td>Qualaroo</td><td>Quickbase</td><td>QuickBooks</td></tr>
<tr><td>QuickBooks Online</td><td>QuickBooks Time</td><td>RabbitMQ</td><td>Raisers Edge NXT</td></tr>
<tr><td>Rebilly</td><td>Reckon</td><td>Reckon Accounts Hosted</td><td>Recurly</td></tr>
<tr><td>Redis</td><td>Redshift</td><td>Reply.io</td><td>REST</td></tr>
<tr><td>Retently</td><td>Rootly</td><td>RSS</td><td>Sage 200</td></tr>
<tr><td>Sage 300</td><td>Sage Cloud Accounting</td><td>Sage Intacct</td><td>SageHR</td></tr>
<tr><td>Salesforce</td><td>Salesforce CRM Analytics</td><td>Salesforce Data 360</td><td>Salesforce Financial Service Cloud</td></tr>
<tr><td>Salesforce Marketing</td><td>Salesforce Marketing Cloud Account Engagement</td><td>Salesforce Pardot</td><td>Salesloft</td></tr>
<tr><td>Samanage</td><td>SAP</td><td>SAP Ariba Procurement</td><td>SAP Ariba Source</td></tr>
<tr><td>SAP Business One</td><td>SAP Business Warehouse</td><td>SAP BusinessObjects BI</td><td>SAP ByDesign</td></tr>
<tr><td>SAP Concur</td><td>SAP Fieldglass</td><td>SAP HANA</td><td>SAP HANA XS Advanced</td></tr>
<tr><td>SAP Hybris C4C</td><td>SAP Netweaver Gateway</td><td>SAP SuccessFactors</td><td>SAP SuccessFactors LMS</td></tr>
<tr><td>SAS Data Sets</td><td>SAS xpt</td><td>Scrapfly</td><td>ScrapingBee</td></tr>
<tr><td>SendGrid</td><td>SendInBlue</td><td>SendPulse</td><td>Sendwithus</td></tr>
<tr><td>Sentry</td><td>ServiceDesk Plus</td><td>ServiceNow</td><td>SFTP</td></tr>
<tr><td>SharePoint</td><td>SharePoint Excel Services</td><td>ShipEngine</td><td>Shippo</td></tr>
<tr><td>ShipStation</td><td>Shopify</td><td>Short.io</td><td>Shortcut</td></tr>
<tr><td>Simplesat</td><td>SingleStore</td><td>Slack</td><td>Smartsheet</td></tr>
<tr><td>Snapchat Ads</td><td>Snowflake</td><td>SpaceX</td><td>Spark</td></tr>
<tr><td>SparkPost</td><td>Splunk</td><td>Spotify</td><td>SQL Analysis Services</td></tr>
<tr><td>SQL Server</td><td>Square</td><td>Stack Exchange</td><td>Strava</td></tr>
<tr><td>Stripe</td><td>Suadeo</td><td>Sugar CRM</td><td>SuiteCRM</td></tr>
<tr><td>Supabase</td><td>Superchat</td><td>SurveyMonkey</td><td>Sybase</td></tr>
<tr><td>Sybase IQ</td><td>Tally</td><td>Tanda</td><td>Tavily</td></tr>
<tr><td>TaxJar</td><td>Teamgate</td><td>Teamwork</td><td>Telegram</td></tr>
<tr><td>Templated</td><td>Teradata</td><td>Testmonitor</td><td>Tickspot</td></tr>
<tr><td>Tier1</td><td>TigerGraph</td><td>Timely</td><td>Todoist</td></tr>
<tr><td>Toggl</td><td>Trello</td><td>Trino</td><td>Twilio</td></tr>
<tr><td>Twitter Ads</td><td>Typeform</td><td>Unbounce</td><td>Vault CRM</td></tr>
<tr><td>Veeva CRM</td><td>Vercel</td><td>Vimeo</td><td>VWO</td></tr>
<tr><td>Wave Financial</td><td>Webex</td><td>Webflow</td><td>Wistia</td></tr>
<tr><td>WooCommerce</td><td>WordPress</td><td>Workable</td><td>Workday</td></tr>
<tr><td>Wrike</td><td>xBase</td><td>Xero</td><td>XML</td></tr>
<tr><td>Yelp</td><td>YouTube Analytics</td><td>ZarMoney</td><td>Zendesk</td></tr>
<tr><td>ZendeskSell</td><td>ZeroBounce</td><td>Zoho Books</td><td>Zoho Creator</td></tr>
<tr><td>Zoho CRM</td><td>Zoho Inventory</td><td>Zoho Projects</td><td>Zoho Recruit</td></tr>
<tr><td>ZohoDesk</td><td>ZohoExpense</td><td>ZohoInvoice</td><td>ZohoMarketingHub</td></tr>
<tr><td>ZohoPeople</td><td>ZohoSubscriptions</td><td>Zoom</td><td>Zuora</td></tr>
<tr><td>... Dozens More</td></tr>
</table>

