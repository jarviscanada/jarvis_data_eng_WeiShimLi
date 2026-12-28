package org.jarvisstockquoteapp.dao;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import org.jarvisstockquoteapp.model.Quote;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import org.jarvisstockquoteapp.model.GlobalQuoteResponse;

import javax.print.DocFlavor;

public class QuoteHttpHelper {

    private static final Logger logger = LoggerFactory.getLogger(QuoteHttpHelper.class);
    private static final String BASE_URL =
            "https://www.alphavantage.co/query?function=GLOBAL_QUOTE";

    private final String apiKey;
    private final OkHttpClient client;
    private final ObjectMapper mapper;

    public QuoteHttpHelper(String apiKey, OkHttpClient client) {
        this.apiKey = apiKey;
        this.client = client;
        this.mapper = new ObjectMapper();
    }

    /**
     * Fetch latest quote data from Alpha Vantage endpoint.
     *
     * TODO: Implement this method. Steps:
     *
     * 1. Validate input: if symbol is null or empty, throw IllegalArgumentException
     *
     * 2. Build the URL: BASE_URL + "&symbol=" + symbol + "&apikey=" + apiKey
     *
     * 3. Create an OkHttp Request and execute it using client.newCall(request).execute()
     *
     * 4. Check if the response is successful (response.isSuccessful())
     *    - If not, throw an IOException with the response code
     *
     * 5. Read the response body as a String: response.body().string()
     *
     * 6. Deserialize JSON using Jackson ObjectMapper:
     *    - First deserialize into GlobalQuoteResponse (the outer wrapper)
     *    - Then extract the Quote from the wrapper via getQuote()
     *    - Alpha Vantage returns: {"Global Quote": {"01. symbol": "MSFT", ...}}
     *
     * 7. Validate the quote: if quote is null or ticker is null/empty,
     *    throw IllegalArgumentException (invalid symbol)
     *
     * 8. Set the timestamp on the quote: Timestamp.from(Instant.now())
     *    (Alpha Vantage doesn't include a pull timestamp)
     *
     * 9. Return the quote
     *
     * 10. Catch IOException and wrap it in IllegalArgumentException
     *
     * @param symbol - stock ticker symbol (e.g. "AAPL", "MSFT")
     * @return Quote with latest data
     * @throws IllegalArgumentException if no data was found for the given symbol
     */
    public Quote fetchQuoteInfo(String symbol) throws IllegalArgumentException {
        if (symbol == null || symbol.trim().isEmpty()){
            throw new IllegalArgumentException("Symbol must not be empty");
        }
        String url = BASE_URL + "&symbol=" + symbol + "&apikey=" + apiKey;

        Request request = new Request.Builder().url(url).build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected response code: " + response.code());
            }

            // Convert the JSON to Java objects, then unwrap the quote
            String json = response.body().string();
            Quote quote = mapper.readValue(json, GlobalQuoteResponse.class).getQuote();

            if (quote == null || quote.getTicker() == null || quote.getTicker().isEmpty()) {
                throw new IllegalArgumentException(
                        "No quote for " + symbol + " (bad symbol, bad API key or rate limit)");
            }

            quote.setTimestamp(Timestamp.from(Instant.now()));
            logger.info("Fetched quote for {}", quote.getTicker());
            return quote;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to fetch quote for " + symbol, e);
        }
    }
}

