package org.bitwisemadness.infinitedungeon.dialogue;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.infinitedungeon.InfiniteDungeon;

/**
 * The dialogue content kind at the game layer: the exported lines load from the
 * datapack, the service resolves the local dialogue before any live fetch, and
 * an absent theme-depth degrades to empty rather than fabricating lines.
 */
@GameTestHolder(InfiniteDungeon.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DialogueGameTests {

    private DialogueGameTests() {
    }

    /** The exported crimson depth-3 dialogue loads, speaker and lines intact. */
    @GameTest(template = "empty")
    public static void dialogue_index_serves_the_exported_lines(GameTestHelper helper) {
        var dialogue = DialogueIndex.load(helper.getLevel()).pick("crimson", 3, 1L);
        helper.assertTrue(dialogue.isPresent(), "the exported crimson depth-3 dialogue must load");
        helper.assertTrue("The Emberwright".equals(dialogue.get().speaker()),
                "the speaker must round-trip, got " + dialogue.get().speaker());
        helper.assertTrue(!dialogue.get().lines().isEmpty(), "the dialogue must carry lines");
        helper.succeed();
    }

    /** The service returns the local dialogue; it never reaches the live fetch. */
    @GameTest(template = "empty")
    public static void dialogue_service_resolves_local(GameTestHelper helper) {
        var local = DialogueService.local(helper.getLevel(), "crimson", 3, 1L);
        helper.assertTrue(local.isPresent(), "the local index must serve the dialogue");
        var resolved = DialogueService.resolve(helper.getLevel(), "crimson", 3, 1L);
        helper.assertTrue(resolved.isPresent() && resolved.get().equals(local.get()),
                "resolve must return the local dialogue when one exists");
        helper.succeed();
    }

    /** An absent theme-depth yields no dialogue. */
    @GameTest(template = "empty")
    public static void missing_dialogue_is_empty(GameTestHelper helper) {
        helper.assertTrue(DialogueIndex.load(helper.getLevel()).pick("stone", 99, 1L).isEmpty(),
                "an absent theme-depth must yield no dialogue");
        helper.succeed();
    }
}
