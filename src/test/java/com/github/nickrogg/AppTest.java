package com.github.nickrogg;

///////////////////////////////////////////////////////////////////////////////////
// script purpose: tests combat mechanics, movement, and simulation statistics
///////////////////////////////////////////////////////////////////////////////////

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.nickrogg.actions.ActionDefinition;
import com.github.nickrogg.actions.ActionCost;
import com.github.nickrogg.actions.ActionExe;
import com.github.nickrogg.actions.ActionType;
import com.github.nickrogg.actions.TargetingDefinition;
import com.github.nickrogg.actions.effects.DefaultActionEffectResolver;
import com.github.nickrogg.actions.effects.EffectDefinition;
import com.github.nickrogg.actions.effects.WeaponKeywordDefinition;
import com.github.nickrogg.actions.effects.WeaponKeywordResolver;
import com.github.nickrogg.actions.loading.ActionLoader;
import com.github.nickrogg.characters.Attribute;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.characters.Combatant.Condition;
import com.github.nickrogg.combat.ActionResult;
import com.github.nickrogg.combat.CombatEngine;
import com.github.nickrogg.dice.RollContext;
import com.github.nickrogg.environment.CreaturePhysicality;
import com.github.nickrogg.environment.CreatureSize;
import com.github.nickrogg.environment.CreaturePhysicality.CreatureWeight;
import com.github.nickrogg.environment.Grid;
import com.github.nickrogg.environment.Position;
import com.github.nickrogg.simulation.EncounterResult;
import com.github.nickrogg.simulation.SimulationConfig;
import com.github.nickrogg.simulation.SimulationRunner;

class AppTest
{
    @Test
    void testApp()
    {
        assertEquals(1, 1);
    }

    @Test
    void testMoveActionCountsAreBasedOnWeight()
    {
        assertEquals(4,
            new CreaturePhysicality(CreatureSize.TINY, CreatureWeight.TINY).getMoveActionsPerTurn());
        assertEquals(3,
            new CreaturePhysicality(CreatureSize.MEDIUM, CreatureWeight.SMALL).getMoveActionsPerTurn());
        assertEquals(2,
            new CreaturePhysicality(CreatureSize.HUGE, CreatureWeight.MEDIUM).getMoveActionsPerTurn());
        assertEquals(1,
            new CreaturePhysicality(CreatureSize.GARGANTUAN, CreatureWeight.LARGE).getMoveActionsPerTurn());
    }

    @Test
    void testNaturalRangeActionsUseEachCombatantsRange()
    {
        Grid grid = new Grid(5, 5);
        Combatant actor = new Combatant("Zaiith", 10, 1);
        Combatant target = new Combatant("Target", 10, 1);
        grid.placeCombatant(actor, new Position(0, 0));
        grid.placeCombatant(target, new Position(2, 0));

        ActionDefinition openHand = new ActionLoader()
            .loadAll("/actions.json")
            .stream()
            .filter(action -> action.id().equals("open_hand"))
            .findFirst()
            .orElseThrow();
        ActionExe actionExe = new ActionExe(
            new CombatEngine(1L),
            new DefaultActionEffectResolver(grid),
            grid
        );
        actor.restoreActions();

        assertFalse(actionExe.canExecute(actor, List.of(target), openHand));

        actor.setNaturalRange(10);

        assertTrue(actionExe.canExecute(actor, List.of(target), openHand));
    }

    @Test
    void testOnlyEquippedWeaponActionCanBeUsed()
    {
        Grid grid = new Grid(5, 5);
        Combatant actor = new Combatant("Fighter", 10, 1);
        Combatant target = new Combatant("Target", 10, 1);
        grid.placeCombatant(actor, new Position(0, 0));
        grid.placeCombatant(target, new Position(1, 0));

        ActionDefinition broadsword = new ActionLoader()
            .loadAll("/actions.json")
            .stream()
            .filter(action -> action.id().equals("broadsword"))
            .findFirst()
            .orElseThrow();
        ActionExe actionExe = new ActionExe(
            new CombatEngine(1L),
            new DefaultActionEffectResolver(grid),
            grid
        );
        actor.restoreActions();

        assertFalse(actionExe.canExecute(actor, List.of(target), broadsword));

        actor.setEquippedWeaponId("broadsword");

        assertTrue(actionExe.canExecute(actor, List.of(target), broadsword));
    }

    @Test
    void testAccurateAndFinesseKeywordsModifyAttackRolls()
    {
        Grid grid = new Grid(5, 5);
        Combatant actor = new Combatant("Attacker", 10, 1);
        Combatant target = new Combatant("Target", 10, 1);
        actor.getAttributes().setScore(Attribute.FINESSE, 16);
        actor.setEquippedWeaponId("rondel_dagger");
        grid.placeCombatant(actor, new Position(0, 0));
        grid.placeCombatant(target, new Position(1, 0));
        actor.restoreActions();

        ActionDefinition rondelDagger = new ActionLoader()
            .loadAll("/actions.json")
            .stream()
            .filter(action -> action.id().equals("rondel_dagger"))
            .findFirst()
            .orElseThrow();
        ActionExe actionExe = new ActionExe(
            new CombatEngine(42L),
            new DefaultActionEffectResolver(grid),
            grid
        );

        var targetResult = actionExe
            .execute(actor, List.of(target), rondelDagger)
            .targets()
            .get(0);

        assertEquals(4, targetResult.rollsBefore().size());

        boolean advantageChangedRoll = false;
        List<int[]> rollsBefore = targetResult.rollsBefore();
        List<int[]> rollsAfter = targetResult.rolls();

        for (int index = 0; index < rollsBefore.size(); index++)
        {
            if (rollsBefore.get(index)[0] != rollsAfter.get(index)[0])
            {
                advantageChangedRoll = true;
                break;
            }
        }

        assertTrue(advantageChangedRoll);
    }

    @Test
    void testReliableKeywordIgnoresAttackDisadvantage()
    {
        ActionDefinition broadsword = new ActionLoader()
            .loadAll("/actions.json")
            .stream()
            .filter(action -> action.id().equals("broadsword"))
            .findFirst()
            .orElseThrow();
        ActionDefinition disadvantagedBroadsword = new ActionDefinition(
            broadsword.id(),
            broadsword.name(),
            broadsword.description(),
            broadsword.type(),
            broadsword.range(),
            broadsword.targeting(),
            broadsword.cost(),
            broadsword.keywords(),
            broadsword.effects(),
            new RollContext(broadsword.roll().dicePool(), 0, 1, 0, null),
            broadsword.tags()
        );
        Grid normalGrid = new Grid(5, 5);
        Combatant normalActor = new Combatant("Attacker", 10, 1);
        Combatant normalTarget = new Combatant("Target", 10, 1);
        normalActor.setEquippedWeaponId("broadsword");
        normalGrid.placeCombatant(normalActor, new Position(0, 0));
        normalGrid.placeCombatant(normalTarget, new Position(1, 0));
        normalActor.restoreActions();
        ActionExe normalActionExe = new ActionExe(
            new CombatEngine(17L),
            new DefaultActionEffectResolver(normalGrid),
            normalGrid
        );
        var normalRoll = normalActionExe
            .execute(normalActor, List.of(normalTarget), broadsword)
            .targets()
            .get(0)
            .rolls();
        Grid disadvantagedGrid = new Grid(5, 5);
        Combatant disadvantagedActor = new Combatant("Attacker", 10, 1);
        Combatant disadvantagedTarget = new Combatant("Target", 10, 1);
        disadvantagedActor.setEquippedWeaponId("broadsword");
        disadvantagedGrid.placeCombatant(disadvantagedActor, new Position(0, 0));
        disadvantagedGrid.placeCombatant(disadvantagedTarget, new Position(1, 0));
        disadvantagedActor.restoreActions();
        ActionExe disadvantagedActionExe = new ActionExe(
            new CombatEngine(17L),
            new DefaultActionEffectResolver(disadvantagedGrid),
            disadvantagedGrid
        );
        var reliableRoll = disadvantagedActionExe
            .execute(disadvantagedActor, List.of(disadvantagedTarget), disadvantagedBroadsword)
            .targets()
            .get(0)
            .rolls();

        assertEquals(normalRoll.size(), reliableRoll.size());

        for (int index = 0; index < normalRoll.size(); index++)
        {
            assertArrayEquals(normalRoll.get(index), reliableRoll.get(index));
        }
    }

    @Test
    void testConditionEffectPinsAndRemovesGrappledButLeavesProne()
    {
        Grid grid = new Grid(4, 4);
        Combatant actor = new Combatant("Grappler", 10, 1);
        Combatant target = new Combatant("Target", 10, 1);
        grid.placeCombatant(actor, new Position(0, 0));
        grid.placeCombatant(target, new Position(1, 0));
        ActionExe actionExe = new ActionExe(
            new CombatEngine(1L),
            new DefaultActionEffectResolver(grid),
            grid
        );

        ActionDefinition pinAction = conditionAction(
            "pin",
            new EffectDefinition(
                "condition",
                JsonNodeFactory.instance.objectNode().put("condition", "PINNED")
            ),
            null
        );
        actionExe.execute(actor, List.of(target), pinAction);

        assertTrue(target.hasCondition(Condition.PINNED));
        assertTrue(target.hasCondition(Condition.GRAPPLED));
        assertTrue(target.hasCondition(Condition.PRONE));
        assertEquals(1, actor.getConditionStacks(Condition.GRAPPLING));

        ActionDefinition escapeAction = conditionAction(
            "escape",
            new EffectDefinition(
                "condition",
                JsonNodeFactory.instance.objectNode()
                    .put("condition", "PINNED")
                    .put("operation", "REMOVE")
            ),
            null
        );
        actionExe.execute(actor, List.of(target), escapeAction);

        assertFalse(target.hasCondition(Condition.PINNED));
        assertFalse(target.hasCondition(Condition.GRAPPLED));
        assertTrue(target.hasCondition(Condition.PRONE));
        assertEquals(0, actor.getConditionStacks(Condition.GRAPPLING));
    }

    @Test
    void testConditionEffectStoresAndAddsPoisonStacks()
    {
        Grid grid = new Grid(4, 4);
        Combatant actor = new Combatant("Poisoner", 10, 1);
        Combatant target = new Combatant("Target", 10, 1);
        grid.placeCombatant(actor, new Position(0, 0));
        grid.placeCombatant(target, new Position(1, 0));
        ActionExe actionExe = new ActionExe(
            new CombatEngine(1L),
            new DefaultActionEffectResolver(grid),
            grid
        );

        ActionDefinition poisonAction = conditionAction(
            "poison",
            new EffectDefinition(
                "condition",
                JsonNodeFactory.instance.objectNode()
                    .put("condition", "POISON")
                    .put("stacks", 2)
                    .put("dc", 1)
                    .put("power", 2)
            ),
            null
        );

        actionExe.execute(actor, List.of(target), poisonAction);
        actionExe.execute(actor, List.of(target), poisonAction);

        assertEquals(4, target.getConditionStacks(Condition.POISON));
        assertEquals(1, target.getConditionDc(Condition.POISON));
        assertEquals(2, target.getConditionPower(Condition.POISON));
    }

    @Test
    void testConditionEffectCanRequireHitOrCriticalHit()
    {
        Grid grid = new Grid(4, 4);
        Combatant actor = new Combatant("Attacker", 10, 1);
        Combatant target = new Combatant("Target", 10, 3);
        grid.placeCombatant(actor, new Position(0, 0));
        grid.placeCombatant(target, new Position(1, 0));
        ActionExe actionExe = new ActionExe(
            new CombatEngine(1L),
            new DefaultActionEffectResolver(grid),
            grid
        );

        ActionDefinition onHitAction = conditionAction(
            "on_hit",
            new EffectDefinition(
                "condition",
                JsonNodeFactory.instance.objectNode()
                    .put("condition", "PRONE")
                    .put("onHitOnly", true)
            ),
            new RollContext(Map.of(6, 2), 0, 0, 0, null)
        );
        actionExe.execute(actor, List.of(target), onHitAction);
        assertFalse(target.hasCondition(Condition.PRONE));

        target.ac = 1;
        ActionDefinition onCriticalAction = conditionAction(
            "on_critical",
            new EffectDefinition(
                "condition",
                JsonNodeFactory.instance.objectNode()
                    .put("condition", "TERROR")
                    .put("onCriticalHitOnly", true)
            ),
            new RollContext(Map.of(6, 3), 0, 0, 3, null)
        );
        var result = actionExe.execute(actor, List.of(target), onCriticalAction);

        assertEquals(ActionResult.Degree.CRITICAL_SUCCESS, result.targets().get(0).degree());
        assertEquals(1, target.getConditionStacks(Condition.TERROR));
    }

    @Test
    void testUnderThreatAndProneIncreaseTargetAttackAdvantage()
    {
        Grid normalGrid = new Grid(4, 4);
        Combatant normalAttacker = new Combatant("Attacker", 10, 1);
        Combatant normalTarget = new Combatant("Target", 10, 1);
        normalGrid.placeCombatant(normalAttacker, new Position(0, 0));
        normalGrid.placeCombatant(normalTarget, new Position(1, 0));
        ActionResult.TargetResult normalResult = runTestAttack(
            normalGrid,
            normalAttacker,
            normalTarget,
            23L
        );

        Grid threatenedGrid = new Grid(4, 4);
        Combatant threatenedAttacker = new Combatant("Attacker", 10, 1);
        Combatant threatenedTarget = new Combatant("Target", 10, 1);
        threatenedTarget.addCondition(Condition.UNDER_THREAT, 1, null, 0, 0);
        threatenedGrid.placeCombatant(threatenedAttacker, new Position(0, 0));
        threatenedGrid.placeCombatant(threatenedTarget, new Position(1, 0));
        ActionResult.TargetResult threatenedResult = runTestAttack(
            threatenedGrid,
            threatenedAttacker,
            threatenedTarget,
            23L
        );

        assertTargetAdvantage(normalResult, threatenedResult, 2);

        Grid proneGrid = new Grid(4, 4);
        Combatant proneAttacker = new Combatant("Attacker", 10, 1);
        Combatant proneTarget = new Combatant("Target", 10, 1);
        proneTarget.addCondition(Condition.PRONE, 1, null, 0, 0);
        proneGrid.placeCombatant(proneAttacker, new Position(0, 0));
        proneGrid.placeCombatant(proneTarget, new Position(1, 0));
        ActionResult.TargetResult proneResult = runTestAttack(
            proneGrid,
            proneAttacker,
            proneTarget,
            23L
        );

        assertTargetAdvantage(normalResult, proneResult, 3);
    }

    @Test
    void testFlankedTargetIsUnderThreat()
    {
        Grid normalGrid = new Grid(5, 5);
        Combatant normalAttacker = new Combatant("Attacker", 10, 1);
        Combatant normalTarget = new Combatant("Target", 10, 1);
        normalAttacker.setTeam("Red");
        normalTarget.setTeam("Blue");
        normalGrid.placeCombatant(normalAttacker, new Position(1, 2));
        normalGrid.placeCombatant(normalTarget, new Position(2, 2));
        ActionResult.TargetResult normalResult = runTestAttack(
            normalGrid,
            normalAttacker,
            normalTarget,
            23L
        );

        Grid flankedGrid = new Grid(5, 5);
        Combatant flankingAttacker = new Combatant("Attacker", 10, 1);
        Combatant flankingAlly = new Combatant("Ally", 10, 1);
        Combatant flankedTarget = new Combatant("Target", 10, 1);
        flankingAttacker.setTeam("Red");
        flankingAlly.setTeam("Red");
        flankedTarget.setTeam("Blue");
        flankedGrid.placeCombatant(flankingAttacker, new Position(1, 2));
        flankedGrid.placeCombatant(flankingAlly, new Position(3, 2));
        flankedGrid.placeCombatant(flankedTarget, new Position(2, 2));
        ActionResult.TargetResult flankedResult = runTestAttack(
            flankedGrid,
            flankingAttacker,
            flankedTarget,
            23L
        );

        assertTargetAdvantage(normalResult, flankedResult, 2);
    }

    @Test
    void testUnimplementedKeywordIsReportedWithoutApplyingItsModifiers()
    {
        EffectDefinition extraDie = new EffectDefinition(
            "ADD_DICE",
            JsonNodeFactory.instance.objectNode()
                .put("dieSize", 6)
                .put("count", 1)
        );
        WeaponKeywordResolver resolver = new WeaponKeywordResolver(List.of(
            new WeaponKeywordDefinition("UNIMPLEMENTED", false, List.of(extraDie), List.of())
        ));

        var resolved = resolver.resolve(List.of("UNIMPLEMENTED"), new Combatant("Attacker", 10, 1));

        assertEquals(Set.of("UNIMPLEMENTED"), resolved.unsupportedKeywords());
        assertTrue(resolved.rollModifiers().additionalDice().isEmpty());
        assertTrue(resolved.effects().isEmpty());
    }

    @Test
    void testWeaponStatScalesDamageWithoutAllowingNegativeDamageToHeal()
    {
        Grid grid = new Grid(5, 5);
        Combatant actor = new Combatant("Strong", 10, 1);
        Combatant target = new Combatant("Target", 100, 1);
        actor.getAttributes().setScore(Attribute.STRENGTH, 16);
        actor.setEquippedWeaponId("greatsword");
        grid.placeCombatant(actor, new Position(0, 0));
        grid.placeCombatant(target, new Position(1, 0));
        actor.restoreActions();

        ActionDefinition greatsword = new ActionLoader()
            .loadAll("/actions.json")
            .stream()
            .filter(action -> action.id().equals("greatsword"))
            .findFirst()
            .orElseThrow();
        ActionExe actionExe = new ActionExe(
            new CombatEngine(42L),
            new DefaultActionEffectResolver(grid),
            grid
        );
        var result = actionExe.execute(actor, List.of(target), greatsword);
        int successes = result.targets().get(0).successes();

        assertTrue(result.targets().get(0).hit());
        assertEquals(3 * successes + 3, 100 - target.getHp());

        Grid lowStrengthGrid = new Grid(5, 5);
        Combatant weakActor = new Combatant("Weak", 10, 1);
        Combatant lowArmorTarget = new Combatant("Target", 20, 0);
        weakActor.getAttributes().setScore(Attribute.STRENGTH, 0);
        weakActor.setEquippedWeaponId("greatsword");
        lowStrengthGrid.placeCombatant(weakActor, new Position(0, 0));
        lowStrengthGrid.placeCombatant(lowArmorTarget, new Position(1, 0));
        weakActor.restoreActions();

        ActionExe lowStrengthActionExe = new ActionExe(
            new CombatEngine(7L),
            new DefaultActionEffectResolver(lowStrengthGrid),
            lowStrengthGrid
        );
        lowStrengthActionExe.execute(weakActor, List.of(lowArmorTarget), greatsword);

        assertEquals(20, lowArmorTarget.getHp());
    }

    @Test
    void testMoveActionCostsOneNormalActionAndAddsTwentyFeet()
    {
        Combatant combatant = new Combatant("Mover", 10, 10);
        combatant.setPhysicality(new CreaturePhysicality(
            CreatureSize.LARGE,
            CreatureWeight.LARGE
        ));
        combatant.restoreActions();
        combatant.restoreMovement();

        assertTrue(combatant.startMoveAction());
        assertEquals(3, combatant.getTurnResources().getActions());
        assertEquals(0, combatant.getTurnResources().getMoveActions());
        assertEquals(20, combatant.getCurrentMovement());

        combatant.modifyCurrentMovement(-20);
        assertFalse(combatant.startMoveAction());
    }

    @Test
    void testMovementPoolIsRestoredAtTurnStart()
    {
        Combatant combatant = new Combatant("Mover", 10, 10);
        combatant.restoreActions();
        combatant.restoreMovement();
        combatant.startMoveAction();
        combatant.modifyCurrentMovement(-5);

        combatant.restoreActions();
        combatant.restoreMovement();

        assertEquals(4, combatant.getTurnResources().getActions());
        assertEquals(2, combatant.getTurnResources().getMoveActions());
        assertEquals(0, combatant.getCurrentMovement());
    }

    @Test
    void testTerrorAndExhaustReduceTurnActionsAndArmorClass()
    {
        Combatant affected = new Combatant("Affected", 10, 2);
        affected.addCondition(Condition.TERROR, 4, null, 0, 0);
        affected.restoreActions();

        assertEquals(4, affected.getTurnResources().getActions());
        assertEquals(0, affected.getTurnResources().getFreeActions());

        affected.addCondition(Condition.TERROR, 1, null, 0, 0);
        affected.addCondition(Condition.EXHAUST, 2, null, 0, 0);
        affected.restoreActions();

        assertEquals(2, affected.getTurnResources().getActions());
        assertEquals(0, affected.getTurnResources().getFreeActions());

        affected.addCondition(Condition.TERROR, 1, null, 0, 0);
        assertEquals(1, affected.getArmorClass());

        ActionDefinition attack = new ActionDefinition(
            "ac_test",
            "AC test",
            "",
            ActionType.ATTACK,
            5,
            TargetingDefinition.singleTarget(),
            ActionCost.free(),
            List.of(),
            List.of(),
            new RollContext(Map.of(6, 1), 0, 0, 1, null),
            Set.of()
        );
        Combatant attacker = new Combatant("Attacker", 10, 1);
        ActionResult result = new CombatEngine(1L).rollAttack(attacker, List.of(affected), attack);

        assertEquals(1, result.targets().get(0).requiredSuccesses());
        assertTrue(result.targets().get(0).hit());
    }

    @Test
    void testMovementConditionsApplyOneHalfSpeedAndBlockGrappledTarget()
    {
        Combatant grappler = new Combatant("Grappler", 10, 1);
        grappler.addCondition(Condition.TERROR, 3, null, 0, 0);
        grappler.addCondition(Condition.PRONE, 1, null, 0, 0);
        grappler.addCondition(Condition.GRAPPLING, 1, null, 0, 0);
        grappler.restoreActions();

        assertTrue(grappler.startMoveAction());
        assertEquals(7, grappler.getCurrentMovement());

        Combatant grappled = new Combatant("Grappled", 10, 1);
        grappled.addCondition(Condition.GRAPPLED, 1, grappler, 0, 0);
        grappled.restoreActions();

        assertFalse(grappled.startMoveAction());
        assertEquals(4, grappled.getTurnResources().getActions());
        assertEquals(2, grappled.getTurnResources().getMoveActions());
        assertEquals(0, grappled.getCurrentMovement());
    }

    @Test
    void testBleedingEndsOnlyAfterHpIsActuallyRestored()
    {
        Combatant affected = new Combatant("Bleeding", 10, 1);
        affected.addCondition(Condition.BLEEDING, 1, null, 0, 0);

        affected.modifyHp(-1);
        assertTrue(affected.hasCondition(Condition.BLEEDING));

        affected.modifyHp(1);
        affected.modifyHp(-1);
        assertFalse(affected.hasCondition(Condition.BLEEDING));
    }

    @Test
    void testRunnerExecutesSeededSimulationsAndAggregatesStatistics()
    {
        SimulationConfig config = new SimulationConfig(10, 3, 100L);
        SimulationRunner runner = new SimulationRunner();

        var result = runner.run(config, seed -> {
            String winner;

            if (seed % 2 == 0)
            {
                winner = "Red";
            }
            else
            {
                winner = "Blue";
            }

            return new EncounterResult(
                winner,
                (int) (seed % 4),
                10,
                4,
                3,
                1,
                List.of()
            );
        });

        assertEquals(10, result.encounters().size());
        assertEquals("Red", result.encounters().get(0).winner());
        assertEquals("Blue", result.encounters().get(1).winner());
        assertEquals(10, result.statistics().getSimulations());
        assertEquals(5, result.statistics().getWins("Red"));
        assertEquals(5, result.statistics().getWins("Blue"));
        assertEquals(50.0, result.statistics().getWinRate("Red"));
        assertEquals(1.3, result.statistics().getAverageTurns(), 0.001);
        assertEquals(10.0, result.statistics().getAverageDamage());
        assertEquals(4.0, result.statistics().getAverageAttacks());
        assertEquals(3.0, result.statistics().getAverageHits());
        assertEquals(75.0, result.statistics().getHitRate());
        assertEquals(1.0, result.statistics().getAverageDeaths());

        result.statistics().registerTeam("Green");
        assertEquals(0, result.statistics().getWins("Green"));
        assertEquals(0.0, result.statistics().getWinRate("Green"));
    }

    @Test
    void testSimulationConfigRejectsNonPositiveCounts()
    {
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(1, 0, 0));
    }

    private static ActionDefinition conditionAction(String id, EffectDefinition conditionEffect, RollContext roll)
    {
        return new ActionDefinition(
            id,
            id,
            "",
            ActionType.SPECIAL,
            5,
            TargetingDefinition.singleTarget(),
            ActionCost.free(),
            List.of(),
            List.of(conditionEffect),
            roll,
            Set.of()
        );
    }

    private static ActionResult.TargetResult runTestAttack(Grid grid, Combatant actor, Combatant target, long seed)
    {
        ActionDefinition action = new ActionDefinition(
            "test_attack",
            "Test attack",
            "",
            ActionType.ATTACK,
            5,
            TargetingDefinition.singleTarget(),
            ActionCost.free(),
            List.of(),
            List.of(),
            new RollContext(Map.of(6, 2), 0, 0, 0, null),
            Set.of()
        );
        ActionExe actionExe = new ActionExe(
            new CombatEngine(seed),
            new DefaultActionEffectResolver(grid),
            grid
        );

        return actionExe.execute(actor, List.of(target), action).targets().get(0);
    }

    private static void assertTargetAdvantage(
        ActionResult.TargetResult baseline,
        ActionResult.TargetResult advantaged,
        int expectedAdvantage
    )
    {
        List<int[]> baselineRolls = baseline.rollsBefore();
        List<int[]> advantagedRolls = advantaged.rollsBefore();
        assertEquals(baselineRolls.size(), advantagedRolls.size());

        int baselineTotal = 0;
        int availableIncrease = 0;

        for (int index = 0; index < baselineRolls.size(); index++)
        {
            assertArrayEquals(baselineRolls.get(index), advantagedRolls.get(index));
            baselineTotal += baselineRolls.get(index)[0];
            availableIncrease += baselineRolls.get(index)[1] - baselineRolls.get(index)[0];
        }

        int advantagedTotal = 0;

        for (int[] roll : advantaged.rolls())
        {
            advantagedTotal += roll[0];
        }

        assertEquals(
            baselineTotal + Math.min(expectedAdvantage, availableIncrease),
            advantagedTotal
        );
    }
}
