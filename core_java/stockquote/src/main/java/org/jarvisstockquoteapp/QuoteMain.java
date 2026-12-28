package org.jarvisstockquoteapp;

import okhttp3.OkHttpClient;
import org.jarvisstockquoteapp.dao.QuoteHttpHelper;

public class QuoteMain {
    public static void main(String[] args) {
        String apiKey = System.getenv("ALPHA_VANTAGE_KEY");
        QuoteHttpHelper helper = new QuoteHttpHelper(apiKey, new OkHttpClient());
        System.out.println(helper.fetchQuoteInfo("MSFT"));
    }
}