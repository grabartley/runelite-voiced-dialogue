package com.grahambartley.runelite.voiced.dialogue.speech.openrouter;

import static org.junit.Assert.assertEquals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Set;
import org.junit.Test;

public class OpenRouterProviderTest {

  private static final JsonArray AI_STUDIO_THEN_VERTEX =
      new JsonParser().parse("[\"google-ai-studio\", \"google-vertex\"]").getAsJsonArray();

  @Test
  public void throughputRoutingOnlyAsksForTheFastestHost() {
    JsonObject body = new JsonObject();
    OpenRouterProvider.routeByThroughput(body);

    JsonObject provider = body.getAsJsonObject("provider");
    assertEquals("throughput", provider.get("sort").getAsString());
    assertEquals(Set.of("sort"), provider.keySet());
  }

  @Test
  public void speechRoutingTriesAiStudioThenVertexWithFallbackLeftOn() {
    JsonObject body = new JsonObject();
    OpenRouterProvider.routeSpeech(body);

    JsonObject provider = body.getAsJsonObject("provider");
    assertEquals(AI_STUDIO_THEN_VERTEX, provider.getAsJsonArray("order"));
    assertEquals(
        "a sort, a pin or disabled fallbacks would break the order or the backup",
        Set.of("order"),
        provider.keySet());
  }
}
