package com.grahambartley.runelite.voiced.dialogue.speaker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;

public final class NpcFixtures {

  private static final NpcDemographicAnalyzer BUNDLED_TABLE = bundledTable();

  private NpcFixtures() {}

  public static NPC npc(int activeId, int baseId, String name) {
    NPCComposition composition = mock(NPCComposition.class);
    when(composition.getId()).thenReturn(baseId);
    when(composition.getName()).thenReturn(name);
    NPC npc = mock(NPC.class);
    when(npc.getId()).thenReturn(activeId);
    when(npc.getName()).thenReturn(name);
    when(npc.getComposition()).thenReturn(composition);
    return npc;
  }

  static void assertAttributes(int npcId, String expectedRace, String expectedGender) {
    NpcAttributes attributes = bundledAttributes(npcId);
    assertNotNull("expected a table entry for id " + npcId, attributes);
    assertEquals("race for id " + npcId, expectedRace, attributes.getRace());
    assertEquals("gender for id " + npcId, expectedGender, attributes.getGender());
  }

  static void assertCast(String race, String gender, String origin, int firstId, int lastId) {
    for (int npcId = firstId; npcId <= lastId; npcId++) {
      assertAttributes(npcId, race, gender);
      assertEquals("origin for id " + npcId, origin, bundledAttributes(npcId).getEthnicity());
    }
  }

  private static NpcAttributes bundledAttributes(int npcId) {
    return BUNDLED_TABLE.analyzeNPC(npc(npcId, npcId, null));
  }

  private static NpcDemographicAnalyzer bundledTable() {
    NpcDemographicAnalyzer analyzer = new NpcDemographicAnalyzer();
    analyzer.initialize();
    return analyzer;
  }
}
