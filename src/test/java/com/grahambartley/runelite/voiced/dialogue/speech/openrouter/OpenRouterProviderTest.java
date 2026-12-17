package com.grahambartley.runelite.voiced.dialogue.speech.openrouter;

import static com.grahambartley.runelite.voiced.dialogue.speech.openrouter.OpenRouterRequests.enqueuePcm;
import static com.grahambartley.runelite.voiced.dialogue.speech.openrouter.OpenRouterRequests.keyedConfig;
import static com.grahambartley.runelite.voiced.dialogue.speech.openrouter.OpenRouterRequests.req;
import static com.grahambartley.runelite.voiced.dialogue.speech.openrouter.OpenRouterRequests.sentBody;
import static com.grahambartley.runelite.voiced.dialogue.speech.openrouter.OpenRouterRequests.shutDownQuietly;
import static com.grahambartley.runelite.voiced.dialogue.speech.openrouter.OpenRouterRequests.startedServer;
import static com.grahambartley.runelite.voiced.dialogue.speech.openrouter.OpenRouterRequests.style;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.grahambartley.runelite.voiced.dialogue.VoicedDialogueConfig;
import com.grahambartley.runelite.voiced.dialogue.profile.Emotion;
import com.grahambartley.runelite.voiced.dialogue.profile.VoiceSpec;
import com.grahambartley.runelite.voiced.dialogue.speaker.NpcGender;
import com.grahambartley.runelite.voiced.dialogue.speaker.NpcRace;
import com.grahambartley.runelite.voiced.dialogue.speech.SynthesisRequest;
import com.grahambartley.runelite.voiced.dialogue.speech.TestFixtures;
import java.util.Set;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class OpenRouterProviderTest {

  private static final JsonArray AI_STUDIO_THEN_VERTEX =
      new JsonParser().parse("[\"google-ai-studio\", \"google-vertex\"]").getAsJsonArray();

  private MockWebServer server;
  private OkHttpClient client;

  @Before
  public void setUp() throws Exception {
    server = startedServer();
    client = new OkHttpClient();
  }

  @After
  public void tearDown() {
    shutDownQuietly(server);
  }

  private OpenRouterTtsBackend backend(VoicedDialogueConfig config) {
    return OpenRouterRequests.backend(client, server, config);
  }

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

  @Test
  public void profileAndEmotionTravelInInstructionsSoEveryHostReceivesThem() throws Exception {
    enqueuePcm(server, (short) 1);

    backend(keyedConfig())
        .synthesize(
            new SynthesisRequest(
                "You no take candle!",
                VoiceSpec.npc(NpcRace.TROLL, NpcGender.MALE),
                Emotion.ANGRY,
                TestFixtures.TROLL_PROFILE,
                false,
                false));

    JsonObject body = sentBody(server);
    assertEquals("You no take candle!", body.get("input").getAsString());
    assertEquals(TestFixtures.TROLL_STYLE + " Sounding angry.", style(body));
    assertFalse(
        "options are keyed to one host, so a style there is lost on any other",
        body.getAsJsonObject("provider").has("options"));
  }

  @Test
  public void everySpeechRequestPrefersAiStudio() throws Exception {
    enqueuePcm(server, (short) 1);

    backend(keyedConfig()).synthesize(req());

    assertEquals(
        AI_STUDIO_THEN_VERTEX,
        sentBody(server).getAsJsonObject("provider").getAsJsonArray("order"));
  }
}
