package com.grahambartley.runelite.voiced.dialogue.speech.openrouter;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.grahambartley.runelite.voiced.dialogue.speech.CloudHttp;
import okhttp3.Request;

final class OpenRouterProvider {

  static final String THROUGHPUT_SORT = "throughput";

  static final String GOOGLE_AI_STUDIO = "google-ai-studio";

  static final String GOOGLE_VERTEX = "google-vertex";

  static final String APP_TITLE = "RuneLite Voiced Dialogue";

  static final String APP_URL = "https://github.com/grabartley/runelite-voiced-dialogue";

  private OpenRouterProvider() {}

  static void routeByThroughput(JsonObject body) {
    JsonObject provider = new JsonObject();
    provider.addProperty("sort", THROUGHPUT_SORT);
    body.add("provider", provider);
  }

  static void routeSpeech(JsonObject body) {
    JsonArray order = new JsonArray();
    order.add(GOOGLE_AI_STUDIO);
    order.add(GOOGLE_VERTEX);
    JsonObject provider = new JsonObject();
    provider.add("order", order);
    body.add("provider", provider);
  }

  static Request.Builder attributedRequest(String url, String apiKey) {
    return new Request.Builder()
        .url(url)
        .addHeader("Authorization", "Bearer " + apiKey)
        .addHeader("User-Agent", CloudHttp.USER_AGENT)
        .addHeader("HTTP-Referer", APP_URL)
        .addHeader("X-Title", APP_TITLE);
  }
}
