# London Gift Shop – Retail Data Analytics

# Introduction
London Gift Shop (LGS) sells giftware through its UK online store, and much of its business comes from wholesale buyers. After more than ten years online, sales have levelled off, and the marketing team wants a clearer, data-driven picture of who its customers are and how they buy. LGS has no analytics staff of its own and its IT team is already at capacity, so the company's CTO brought in Jarvis to build a proof of concept (PoC). As the data engineer on this PoC, I analyzed about two years of anonymized transaction history (1 Dec 2009 – 9 Dec 2011, ~1.07M line items, ~5,900 customers) to answer LGS's business questions about customer shopping behaviour.

**How LGS will use the results**

The marketing team will turn these findings into targeted campaigns, such as email campaigns, events and promotions, aimed at both winning new customers and bringing existing ones back:
- Sales, order and cancellation trends show which months drive revenue, so promotions and stock can be planned around peak seasons.
- Monthly active, new and returning user counts show whether marketing is actually acquiring and keeping customers.
- RFM customer segments (Champions, Loyal Customers, At Risk, Hibernating, etc.) tell marketing who should receive which campaign, e.g. win-back emails, loyalty rewards or new-customer offers.

The results are delivered to LGS as a Jupyter Notebook in this GitHub repository.

**Work done and technologies used**
- Set up a **PostgreSQL** data warehouse in a **Docker** container and loaded the LGS retail SQL dump (`psql/retail.sql`), then explored it with SQL (`psql/data_explore.sql`).
- Ran **Jupyter Notebook** in a second Docker container, connected to the warehouse over a Docker bridge network using **SQLAlchemy** and **psycopg2**.
- Loaded and cleaned the data with **Pandas** and **NumPy** (renamed columns to snake_case, cast data types, calculated line/invoice amounts, separated cancelled invoices).
- Analyzed and visualized the data with **Matplotlib**: invoice amount distribution, monthly placed vs. cancelled orders, monthly sales and growth, monthly active users, new vs. existing users.
- Built an **RFM (Recency, Frequency, Monetary)** model to score every customer and group them into 10 marketing segments.

# Implementation
## Project Architecture
The system has three parts: two inside LGS's Azure resource group, and one in the Jarvis analytics environment.

**1. Front-end stack (LGS, Azure).** A customer's browser loads the shop's web pages through the Azure CDN. The CDN caches and serves the site's static content (HTML/CSS, JavaScript and product images), which is stored in Azure Blob Storage.

**2. API stack / back end (LGS, Azure).** When the web app needs data or places an order, the browser calls the shop's APIs. Azure API Management is the single entry point for these calls and routes each request to the right microservice. The microservices run in containers on an Azure Kubernetes Service (AKS) cluster and read and write to Azure SQL Server. That database is the OLTP system that records every transaction in the live store.

**3. Data analytics PoC (Jarvis).** Jarvis cannot access the LGS Azure environment, so the LGS IT team ran an ETL job over a JDBC/ODBC connection to Azure SQL Server. The job extracted transactions from 01/12/2009 to 09/12/2011, removed customers' personal details, and saved the result as `retail.sql`. I loaded that file into a PostgreSQL data warehouse (OLAP) running in Docker, so analytical queries never touch the production database. A Jupyter Notebook container on the same Docker network (`jarvis-net`) reads from the warehouse through SQLAlchemy/psycopg2, and is where all the data wrangling and analysis is done. The finished notebook is delivered to the LGS marketing team on GitHub.

```mermaid
flowchart TB
    B([Customer's Browser])

    subgraph AZ["LGS – Azure Resource Group"]
        direction TB
        subgraph FES["Front-end Stack"]
            direction LR
            CDN[Azure CDN] --> BLOB[(Azure Blob Storage<br/>HTML/CSS · JS · Images)]
        end
        subgraph APIS["API Stack (Back end)"]
            direction LR
            APIM[Azure API Management] --> AKS[AKS Cluster<br/>Microservices]
            AKS --> SQL[(Azure SQL Server<br/>OLTP)]
        end
    end

    B -- "Web pages" --> CDN
    B -- "API calls" --> APIM

    SQL -- "ETL via JDBC/ODBC<br/>PII removed" --> DUMP[/retail.sql/]

    subgraph JV["Jarvis Data Analytics PoC (Docker · jarvis-net)"]
        direction LR
        DW[(PostgreSQL<br/>Data Warehouse – OLAP)] -- "SQLAlchemy / psycopg2" --> NB[Jupyter Notebook<br/>Pandas · NumPy · Matplotlib<br/>Data Wrangling & Analytics]
    end

    DUMP --> DW
    NB -- "Results shared on GitHub" --> MKT([LGS Marketing Team])
```

## Data Analytics and Wrangling
The full analysis is in the notebook: [retail_data_analytics_wrangling.ipynb](./python_data_wrangling/retail_data_analytics_wrangling.ipynb)

**Key RFM segment results**

| Segment | Customers | Avg. Orders | Avg. Spend (£) |
|---|---:|---:|---:|
| Champions | 858 | 23.5 | 10,490 |
| Loyal Customers | 1,148 | 11.9 | 3,970 |
| Can't Lose | 85 | 17.7 | 5,726 |
| At Risk | 752 | 4.7 | 1,157 |
| Potential Loyalists | 742 | 3.0 | 900 |
| Need Attention | 272 | 3.7 | 1,100 |
| About to Sleep | 380 | 1.5 | 493 |
| Promising | 115 | 1.0 | 323 |
| New Customers | 55 | 1.0 | 362 |
| Hibernating | 1,535 | 1.3 | 340 |

**How LGS can use this data to increase revenue**
- **Protect the top customers.** Champions and Loyal Customers (~2,000 customers) spend far more than everyone else. Give them a VIP/loyalty program, early access to new collections and volume discounts for wholesalers, and ask them for referrals.
- **Win back high-value customers before they leave.** "Can't Lose" customers have bought very often and spent a lot but have not ordered recently. They should get personal outreach and a time-limited win-back offer. "At Risk" customers (752) can get an automated reminder campaign showing products they used to buy.
- **Grow the middle.** Potential Loyalists and Need Attention customers buy occasionally. Product recommendations, bundles and free-shipping thresholds can raise their order frequency and basket size.
- **Convert new and one-time buyers.** New Customers and Promising customers have ordered only once. A welcome series and a second-purchase discount help turn the first order into a habit.
- **Spend less on Hibernating customers.** This is the largest group (1,535) but the lowest value. Include them only in low-cost seasonal campaigns instead of expensive targeted marketing.
- **Plan around seasonality.** Monthly sales peak heading into the holiday season, so LGS should time stock levels and its biggest campaigns for late Q3–Q4, and use the slower months for retention campaigns.
- **Reduce cancellations.** Monthly cancelled orders should be monitored; finding the products or customers behind most cancellations can recover lost revenue.

# Improvements
1. **Use the dataset's last transaction date for Recency.** Recency is currently measured against today's date, so every value is very large (5,000+ days). Measuring from the day after the last invoice would make recency scores easier to read and explain.
2. **Handle cancellations and returns more carefully in RFM.** Some customers have negative monetary values because of cancelled invoices. Matching cancellations to their original orders (and filtering out non-product stock codes such as postage and manual adjustments) would give cleaner segments.
3. **Automate the pipeline and add a dashboard.** Schedule a regular ETL from the LGS database into the warehouse and publish results in a BI dashboard (e.g. Power BI or Tableau) so the marketing team can track segments and KPIs without running the notebook. Product-level analysis (best sellers, frequently-bought-together items) and per-country breakdowns could be added as well.