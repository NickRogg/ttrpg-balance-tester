package com.github.nickrogg;

//////////////////////////////////////////////////////////////////////////////////////////
// script purpose: provides the command-line and Swing interfaces for configuring and
//                  running combat simulations and viewing balance reports
//////////////////////////////////////////////////////////////////////////////////////////

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Scanner;
import java.util.TreeSet;
import java.util.TreeMap;
import java.util.LinkedHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import com.github.nickrogg.characters.Attribute;
import com.github.nickrogg.characters.Combatant;
import com.github.nickrogg.combat.CombatEngine;
import com.github.nickrogg.environment.CreaturePhysicality;
import com.github.nickrogg.environment.CreaturePhysicality.CreatureWeight;
import com.github.nickrogg.environment.CreatureSize;
import com.github.nickrogg.environment.Grid;
import com.github.nickrogg.environment.Position;
import com.github.nickrogg.actions.ActionDefinition;
import com.github.nickrogg.actions.ActionExe;
import com.github.nickrogg.actions.loading.ActionLoader;
import com.github.nickrogg.actions.effects.DefaultActionEffectResolver;
import com.github.nickrogg.actions.effects.ActionEffectResolver;
import com.github.nickrogg.actions.effects.WeaponKeywordLoader;
import com.github.nickrogg.actions.effects.WeaponKeywordResolver;
import com.github.nickrogg.ai.CombatAI;
import com.github.nickrogg.simulation.EncounterBuilder;
import com.github.nickrogg.simulation.EncounterResult;
import com.github.nickrogg.simulation.SimulationConfig;
import com.github.nickrogg.simulation.SimulationResult;
import com.github.nickrogg.simulation.SimulationRunner;


public final class Main
{
    public static void main(String[] args)
    {
        boolean useCli = GraphicsEnvironment.isHeadless();

        for (String arg : args)
        {
            if (arg.equals("--cli"))
            {
                useCli = true;
            }
        }

        if (useCli)
        {
            runCli();
            return;
        }

        SwingUtilities.invokeLater(Main::showSimulatorWindow);
    }

    private static void runCli()
    {
        ActionLoader actionLoader = new ActionLoader();
        List<ActionDefinition> availableActions = actionLoader.loadAll("/actions.json");
        WeaponKeywordResolver keywordResolver = new WeaponKeywordResolver(
            new WeaponKeywordLoader().loadAll("/weaponKeywords.json")
        );

        int defaultThreads = Runtime.getRuntime().availableProcessors();
        int simulations;
        int threads;
        boolean runSequentially;
        List<CombatantSetup> combatantSetups;
        Set<String> teamNames;

        try (Scanner scanner = new Scanner(System.in))
        {
            System.out.println("=== TTRPG Balance Tester ===");
            simulations = readPositiveInteger(scanner, "Number of simulations", 100);
            runSequentially = readBoolean(scanner, "Run sequentially", false);

            if (runSequentially)
            {
                threads = 1;
            }
            else
            {
                threads = readPositiveInteger(scanner, "Number of threads", defaultThreads);
            }
            combatantSetups = readCombatantSetups(scanner, availableActions);
            teamNames = getTeamNames(combatantSetups);
        }

        if (runSequentially)
        {
            System.out.println("Running sequentially");
        }
        else
        {
            System.out.println("Running in parallel (" + threads + " threads)");
        }
        printUnsupportedWeaponKeywordWarning(combatantSetups, availableActions, keywordResolver);

        SimulationConfig config = new SimulationConfig(simulations, threads, 12345L);
        SimulationRunner runner = new SimulationRunner();
        SimulationResult result = runner.run(
            config,
            seed -> runEncounter(
                seed,
                availableActions,
                combatantSetups,
                teamNames.size(),
                keywordResolver
            )
        );

        for (String teamName : teamNames)
        {
            result.statistics().registerTeam(teamName);
        }

        result.statistics().printReport();
        System.out.print(formatExampleMatch(result.encounters().get(0), "EXAMPLE MATCH"));
    }

    private static void showSimulatorWindow()
    {
        ActionLoader actionLoader = new ActionLoader();
        List<ActionDefinition> availableActions = actionLoader.loadAll("/actions.json");
        WeaponKeywordResolver keywordResolver = new WeaponKeywordResolver(
            new WeaponKeywordLoader().loadAll("/weaponKeywords.json")
        );
        List<ActionDefinition> weapons = availableActions.stream()
            .filter(action -> action.tags().contains("weapon"))
            .toList();

        if (weapons.isEmpty())
        {
            throw new IllegalStateException("The action library contains no weapons.");
        }

        DefaultTableModel combatantModel = createCombatantTableModel();
        combatantModel.addRow(defaultCombatantRow("Team 1", "Combatant 1"));
        combatantModel.addRow(defaultCombatantRow("Team 2", "Combatant 2"));

        JTable combatantTable = new JTable(combatantModel);
        combatantTable.setRowHeight(24);
        combatantTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        combatantTable.getColumnModel().getColumn(2).setCellEditor(
            new DefaultCellEditor(new JComboBox<>(
                weapons.stream().map(ActionDefinition::name).toArray(String[]::new)
            ))
        );

        JTextField simulationsField = new JTextField("100", 8);
        JTextField threadsField = new JTextField(
            Integer.toString(Runtime.getRuntime().availableProcessors()),
            8
        );
        JTextField generationsField = new JTextField("5", 8);
        JCheckBox randomizeWeaponsCheckBox = new JCheckBox(
            "Randomize weapons for generations 1+",
            true
        );
        JCheckBox runSequentiallyCheckBox = new JCheckBox("Run sequentially");
        runSequentiallyCheckBox.addActionListener(event ->
            threadsField.setEnabled(!runSequentiallyCheckBox.isSelected())
        );
        JTextArea resultsArea = new JTextArea(10, 80);
        resultsArea.setEditable(false);
        resultsArea.setLineWrap(false);

        JButton addCombatantButton = new JButton("Add combatant");
        JButton duplicateCombatantButton = new JButton("Duplicate selected");
        JButton removeCombatantButton = new JButton("Remove selected");
        JButton runButton = new JButton("Run simulations");

        addCombatantButton.addActionListener(event ->
        {
            String team = "Team 1";
            int selectedRow = combatantTable.getSelectedRow();

            if (selectedRow >= 0)
            {
                team = String.valueOf(combatantModel.getValueAt(selectedRow, 0));
            }

            combatantModel.addRow(defaultCombatantRow(
                team,
                "Combatant " + (combatantModel.getRowCount() + 1)
            ));
        });

        duplicateCombatantButton.addActionListener(event ->
        {
            int selectedRow = combatantTable.getSelectedRow();

            if (selectedRow < 0)
            {
                JOptionPane.showMessageDialog(
                    null,
                    "Select a combatant row to duplicate.",
                    "No combatant selected",
                    JOptionPane.INFORMATION_MESSAGE
                );
                return;
            }

            int modelRow = combatantTable.convertRowIndexToModel(selectedRow);
            Object[] duplicate = new Object[combatantModel.getColumnCount()];

            for (int column = 0; column < combatantModel.getColumnCount(); column++)
            {
                duplicate[column] = combatantModel.getValueAt(modelRow, column);
            }

            String originalName = String.valueOf(duplicate[1]).trim();
            String duplicateName = originalName + " Copy";
            int suffix = 2;
            boolean nameInUse = true;

            while (nameInUse)
            {
                nameInUse = false;

                for (int row = 0; row < combatantModel.getRowCount(); row++)
                {
                    if (String.valueOf(combatantModel.getValueAt(row, 1)).equalsIgnoreCase(duplicateName))
                    {
                        nameInUse = true;
                        duplicateName = originalName + " Copy " + suffix;
                        suffix++;
                        break;
                    }
                }
            }

            duplicate[1] = duplicateName;
            combatantModel.addRow(duplicate);
            int newRow = combatantTable.convertRowIndexToView(combatantModel.getRowCount() - 1);
            combatantTable.setRowSelectionInterval(newRow, newRow);
        });

        removeCombatantButton.addActionListener(event ->
        {
            int selectedRow = combatantTable.getSelectedRow();

            if (selectedRow >= 0)
            {
                combatantModel.removeRow(selectedRow);
            }
        });

        runButton.addActionListener(event ->
        {
            if (combatantTable.isEditing())
            {
                combatantTable.getCellEditor().stopCellEditing();
            }

            try
            {
                int simulations = parsePositiveField(simulationsField, "Simulation count");
                boolean runSequentially = runSequentiallyCheckBox.isSelected();
                int threads;

                if (runSequentially)
                {
                    threads = 1;
                }
                else
                {
                    threads = parsePositiveField(threadsField, "Thread count");
                }

                int generations = parseNonNegativeField(generationsField, "Additional generation count");
                boolean shouldRandomizeWeapons = randomizeWeaponsCheckBox.isSelected();
                List<CombatantSetup> setups = readCombatantTable(combatantModel, availableActions);
                int teamCount = getTeamNames(setups).size();

                runButton.setEnabled(false);
                resultsArea.setText("Running simulations...");

                SwingWorker<String, Void> worker = new SwingWorker<>()
                {
                    @Override
                    protected String doInBackground()
                    {
                        Set<String> teamNames = getTeamNames(setups);
                        StringBuilder reports = new StringBuilder();
                        String baselineExample = null;

                        reports.append("Executing in: ");

                        if (runSequentially)
                        {
                            reports.append("sequential");
                        }
                        else
                        {
                            reports.append("parallel (" + threads + " threads)");
                        }

                        reports.append("\n\n");

                        // Keep generation zero as the selected-weapon baseline.
                        for (int generation = 0; generation <= generations; generation++)
                        {
                            List<CombatantSetup> generationSetups;

                            if (generation > 0 && shouldRandomizeWeapons)
                            {
                                generationSetups = randomizeWeapons(setups, weapons);
                            }
                            else
                            {
                                generationSetups = setups;
                            }

                            SimulationConfig config = new SimulationConfig(simulations, threads, 12345L);
                            SimulationResult result = new SimulationRunner().run(
                                config,
                                seed -> runEncounter(
                                    seed,
                                    availableActions,
                                    generationSetups,
                                    teamCount,
                                    keywordResolver
                                )
                            );

                            for (String teamName : teamNames)
                            {
                                result.statistics().registerTeam(teamName);
                            }

                            reports.append("=== GENERATION ").append(generation);

                            if (generation == 0)
                            {
                                reports.append(" | Configured weapons (baseline)");
                            }
                            else if (shouldRandomizeWeapons)
                            {
                                reports.append(" | Randomized weapons");
                            }
                            else
                            {
                                reports.append(" | Configured weapons");
                            }

                            reports.append(" ===\n");
                            reports.append(formatReport(
                                result,
                                teamNames,
                                getUnsupportedWeaponKeywords(
                                    generationSetups,
                                    availableActions,
                                    keywordResolver
                                )
                            ));

                            if (generation == 0)
                            {
                                baselineExample = formatExampleMatch(
                                    result.encounters().get(0),
                                    "EXAMPLE MATCH FROM GENERATION 0"
                                );
                            }

                            reports.append('\n');
                        }

                        if (baselineExample != null)
                        {
                            reports.append(baselineExample);
                        }

                        return reports.toString();
                    }

                    @Override
                    protected void done()
                    {
                        try
                        {
                            resultsArea.setText(get());
                            resultsArea.setCaretPosition(0);
                        }
                        catch (InterruptedException exception)
                        {
                            Thread.currentThread().interrupt();
                            resultsArea.setText(
                                "The UI thread was interrupted before the results could be displayed."
                            );
                        }
                        catch (ExecutionException exception)
                        {
                            Throwable cause = exception.getCause();
                            String message = "Unknown simulation error.";

                            if (cause != null)
                            {
                                message = cause.toString();
                            }

                            resultsArea.setText("Simulation failed: " + message);
                        }
                        finally
                        {
                            runButton.setEnabled(true);
                        }
                    }
                };
                worker.execute();
            }
            catch (IllegalArgumentException exception)
            {
                JOptionPane.showMessageDialog(
                    null,
                    exception.getMessage(),
                    "Invalid simulation setup",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        });

        JPanel settingsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        settingsPanel.add(new JLabel("Simulations:"));
        settingsPanel.add(simulationsField);
        settingsPanel.add(new JLabel("Threads:"));
        settingsPanel.add(threadsField);
        settingsPanel.add(runSequentiallyCheckBox);
        settingsPanel.add(new JLabel("Additional generations:"));
        settingsPanel.add(generationsField);
        settingsPanel.add(randomizeWeaponsCheckBox);
        settingsPanel.add(new JLabel("Generation 0 uses configured weapons."));
        settingsPanel.add(new JLabel("Weapon pool: all catalogued weapons."));

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonsPanel.add(addCombatantButton);
        buttonsPanel.add(duplicateCombatantButton);
        buttonsPanel.add(removeCombatantButton);
        buttonsPanel.add(runButton);

        JSplitPane contentSplit = new JSplitPane(
            JSplitPane.VERTICAL_SPLIT,
            new JScrollPane(combatantTable),
            new JScrollPane(resultsArea)
        );
        contentSplit.setResizeWeight(0.65);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(settingsPanel, BorderLayout.NORTH);
        content.add(contentSplit, BorderLayout.CENTER);
        content.add(buttonsPanel, BorderLayout.SOUTH);
        content.setPreferredSize(new Dimension(1200, 650));

        JFrame frame = new JFrame("TTRPG Balance Tester");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(content);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static DefaultTableModel createCombatantTableModel()
    {
        String[] columns =
        {
            "Team", "Name", "Weapon", "HP", "AC", "Initiative", "Range",
            "Size", "Weight", "STR", "FIN", "CON", "INT", "CNN", "CHA"
        };

        return new DefaultTableModel(columns, 0);
    }

    private static Object[] defaultCombatantRow(String team, String name)
    {
        return new Object[]
        {
            team, name, "Open Hand", "6", "1", "10", "5",
            CreatureSize.MEDIUM.name(),
            CreatureWeight.MEDIUM.name(),
            "10", "10", "10", "10", "10", "10"
        };
    }

    private static int parsePositiveField(JTextField field, String label)
    {
        String input = field.getText().trim();

        try
        {
            int value = Integer.parseInt(input);

            if (value > 0)
            {
                return value;
            }
        }
        catch (NumberFormatException exception)
        {
            throw new IllegalArgumentException(label + " must be a whole number greater than zero.");
        }

        throw new IllegalArgumentException(label + " must be a whole number greater than zero.");
    }

    private static int parseNonNegativeField(JTextField field, String label)
    {
        String input = field.getText().trim();

        try
        {
            int value = Integer.parseInt(input);

            if (value >= 0)
            {
                return value;
            }
        }
        catch (NumberFormatException exception)
        {
            throw new IllegalArgumentException(label + " must be a whole number zero or greater.");
        }

        throw new IllegalArgumentException(label + " must be a whole number zero or greater.");
    }

    private static List<CombatantSetup> readCombatantTable(
        DefaultTableModel model, List<ActionDefinition> availableActions
    )
    {
        Map<String, Integer> teamIndices = new LinkedHashMap<>();
        Map<String, String> teamNames = new LinkedHashMap<>();
        List<CombatantSetup> setups = new ArrayList<>();

        for (int row = 0; row < model.getRowCount(); row++)
        {
            String team = tableText(model, row, 0, "Team");
            String teamKey = team.toLowerCase(Locale.ROOT);
            String previousTeamName = teamNames.putIfAbsent(teamKey, team);

            if (previousTeamName != null && !previousTeamName.equals(team))
            {
                throw new IllegalArgumentException("Team names must not differ only by capitalization.");
            }

            int teamIndex = teamIndices.computeIfAbsent(teamKey, key -> teamIndices.size());
            String name = tableText(model, row, 1, "Name");
            String weaponId = resolveWeaponId(
                tableText(model, row, 2, "Weapon"),
                availableActions
            );
            int hitPoints = parseTableInteger(model, row, 3, "HP", true);
            int armorClass = parseTableInteger(model, row, 4, "AC", true);
            int initiative = parseTableInteger(model, row, 5, "Initiative", false);
            int naturalRange = parseTableInteger(model, row, 6, "Range", true);
            CreatureSize size = parseTableEnum(model, row, 7, "Size", CreatureSize.class);
            CreatureWeight weight = parseTableEnum(model, row, 8, "Weight", CreatureWeight.class);
            Map<Attribute, Integer> attributes = new EnumMap<>(Attribute.class);
            Attribute[] attributeValues = Attribute.values();

            for (int index = 0; index < attributeValues.length; index++)
            {
                attributes.put(
                    attributeValues[index],
                    parseTableInteger(model, row, 9 + index, attributeValues[index].name(), true)
                );
            }

            setups.add(new CombatantSetup(
                name,
                team,
                teamIndex,
                hitPoints,
                armorClass,
                initiative,
                naturalRange,
                weaponId,
                new CreaturePhysicality(size, weight),
                attributes
            ));
        }

        if (teamNames.size() < 2)
        {
            throw new IllegalArgumentException("Add combatants to at least two different teams.");
        }

        return List.copyOf(setups);
    }

    private static List<CombatantSetup> randomizeWeapons(List<CombatantSetup> setups, List<ActionDefinition> weapons)
    {
        List<CombatantSetup> randomized = new ArrayList<>();

        for (CombatantSetup setup : setups)
        {
            ActionDefinition weapon = weapons.get(
                ThreadLocalRandom.current().nextInt(weapons.size())
            );
            randomized.add(new CombatantSetup(
                setup.name(),
                setup.team(),
                setup.teamIndex(),
                setup.hitPoints(),
                setup.armorClass(),
                setup.initiative(),
                setup.naturalRange(),
                weapon.id(),
                setup.physicality(),
                setup.attributes()
            ));
        }

        return List.copyOf(randomized);
    }

    private static String tableText(DefaultTableModel model, int row, int column, String label)
    {
        Object value = model.getValueAt(row, column);
        String text = String.valueOf(value).trim();

        if (text.isEmpty() || text.equals("null"))
        {
            throw new IllegalArgumentException(label + " cannot be blank.");
        }

        return text;
    }

    private static int parseTableInteger(
        DefaultTableModel model,
        int row,
        int column,
        String label,
        boolean mustBePositive
    )
    {
        String input = tableText(model, row, column, label);
        int value;

        try
        {
            value = Integer.parseInt(input);
        }
        catch (NumberFormatException exception)
        {
            throw new IllegalArgumentException(label + " must be a whole number.");
        }

        if (mustBePositive && value <= 0)
        {
            throw new IllegalArgumentException(label + " must be greater than zero.");
        }

        return value;
    }

    private static <T extends Enum<T>> T parseTableEnum(
        DefaultTableModel model,
        int row,
        int column,
        String label,
        Class<T> enumType
    )
    {
        String input = tableText(model, row, column, label);

        try
        {
            return Enum.valueOf(enumType, input.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException exception)
        {
            throw new IllegalArgumentException(label + " must be one of " + enumOptions(enumType) + ".");
        }
    }

    private static String resolveWeaponId(String weaponName, List<ActionDefinition> availableActions)
    {
        for (ActionDefinition action : availableActions)
        {
            if (action.tags().contains("weapon")
                && (action.id().equalsIgnoreCase(weaponName)
                    || action.name().equalsIgnoreCase(weaponName)))
            {
                return action.id();
            }
        }

        throw new IllegalArgumentException("Unknown weapon: " + weaponName);
    }

    private static String formatReport(SimulationResult result, Set<String> teamNames, Set<String> unsupportedKeywords)
    {
        var statistics = result.statistics();
        StringBuilder report = new StringBuilder();
        report.append("=== SIMULATION REPORT ===\n");
        report.append("Simulations: ").append(statistics.getSimulations()).append('\n');

        for (String teamName : new TreeSet<>(teamNames))
        {
            report.append(String.format(
                Locale.ROOT,
                "%s wins: %d (%.2f%%)%n",
                teamName,
                statistics.getWins(teamName),
                statistics.getWinRate(teamName)
            ));
        }

        report.append(String.format(Locale.ROOT, "Draws: %d (%.2f%%)%n",
            statistics.getDraws(), statistics.getDrawRate()));
        report.append(String.format(Locale.ROOT, "Average rounds: %.2f%n",
            statistics.getAverageTurns()));
        report.append(String.format(Locale.ROOT, "Round standard deviation: %.2f%n",
            statistics.getStandardDeviationTurns()));
        report.append(String.format(Locale.ROOT, "Average damage: %.2f%n",
            statistics.getAverageDamage()));
        report.append(String.format(Locale.ROOT, "Average attacks: %.2f%n",
            statistics.getAverageAttacks()));
        report.append(String.format(Locale.ROOT, "Average hits: %.2f%n",
            statistics.getAverageHits()));
        report.append(String.format(Locale.ROOT, "Hit rate: %.2f%%%n",
            statistics.getHitRate()));
        report.append(String.format(Locale.ROOT, "Total attacks: %d%n",
            statistics.getTotalAttacks()));
        report.append(String.format(Locale.ROOT, "Total hits: %d%n",
            statistics.getTotalHits()));
        report.append(String.format(Locale.ROOT, "Total effective damage: %d%n",
            statistics.getTotalDamage()));
        report.append(String.format(Locale.ROOT, "Effective damage per attack: %.2f%n",
            statistics.getAverageDamagePerAttack()));
        report.append(String.format(Locale.ROOT, "Effective damage per hit: %.2f%n",
            statistics.getAverageDamagePerHit()));
        report.append(String.format(Locale.ROOT, "Average deaths: %.2f%n",
            statistics.getAverageDeaths()));

        Map<String, EncounterResult.WeaponUsage> weaponUsage = statistics.getWeaponUsage();

        if (!weaponUsage.isEmpty())
        {
            report.append("\n=== WEAPON PERFORMANCE ===\n");

            for (Map.Entry<String, EncounterResult.WeaponUsage> entry : new TreeMap<>(weaponUsage).entrySet())
            {
                EncounterResult.WeaponUsage usage = entry.getValue();

                double weaponHitRate;
                if (usage.attacks() == 0)
                {
                    weaponHitRate = 0.0;
                }
                else
                {
                    weaponHitRate = 100.0 * usage.hits() / usage.attacks();
                }

                double damagePerAttack;
                if (usage.attacks() == 0)
                {
                    damagePerAttack = 0.0;
                }
                else
                {
                    damagePerAttack = (double) usage.effectiveDamage() / usage.attacks();
                }

                double damagePerHit;
                if (usage.hits() == 0)
                {
                    damagePerHit = 0.0;
                }
                else {
                    damagePerHit = (double) usage.effectiveDamage() / usage.hits();
                }

                report.append(String.format(
                    Locale.ROOT,
                    "%s [%s]: attacks %d | hits %d (%.2f%%) | effective damage %d"
                        + " | damage/attack %.2f | damage/hit %.2f%n",
                    usage.name(),
                    entry.getKey(),
                    usage.attacks(),
                    usage.hits(),
                    weaponHitRate,
                    usage.effectiveDamage(),
                    damagePerAttack,
                    damagePerHit
                ));
            }
        }

        if (!unsupportedKeywords.isEmpty())
        {
            report.append("\nNot yet simulated for these weapons: ")
                .append(new TreeSet<>(unsupportedKeywords))
                .append('\n');
        }

        return report.toString();
    }

    private static String formatExampleMatch(EncounterResult encounter, String heading)
    {
        StringBuilder report = new StringBuilder("\n=== ")
            .append(heading)
            .append(" ===\n");

        for (String line : encounter.combatLog())
        {
            report.append(line).append('\n');
        }

        return report.toString();
    }

    private static Set<String> getUnsupportedWeaponKeywords(
        List<CombatantSetup> combatantSetups,
        List<ActionDefinition> availableActions,
        WeaponKeywordResolver keywordResolver
    )
    {
        Set<String> equippedWeaponIds = new HashSet<>();

        for (CombatantSetup setup : combatantSetups)
        {
            equippedWeaponIds.add(setup.equippedWeaponId());
        }

        List<ActionDefinition> selectedWeaponActions = new ArrayList<>();

        for (ActionDefinition action : availableActions)
        {
            if (equippedWeaponIds.contains(action.id()))
            {
                selectedWeaponActions.add(action);
            }
        }

        return keywordResolver.getUnimplementedKeywords(selectedWeaponActions);
    }

    private static void printUnsupportedWeaponKeywordWarning(
        List<CombatantSetup> combatantSetups,
        List<ActionDefinition> availableActions,
        WeaponKeywordResolver keywordResolver
    )
    {
        Set<String> unsupportedKeywords = getUnsupportedWeaponKeywords(
            combatantSetups,
            availableActions,
            keywordResolver
        );

        if (!unsupportedKeywords.isEmpty())
        {
            System.out.println(
                "Warning: these selected weapon keywords are catalogued but not simulated yet: "
                + new TreeSet<>(unsupportedKeywords)
            );
        }
    }

    private static EncounterResult runEncounter(
        long seed,
        List<ActionDefinition> availableActions,
        List<CombatantSetup> combatantSetups,
        int teamCount,
        WeaponKeywordResolver keywordResolver
    )
    {
        CombatEngine combatEngine = new CombatEngine(seed);
        Grid grid = new Grid(20, 20);
        ActionEffectResolver effectResolver = new DefaultActionEffectResolver(grid);
        ActionExe actionExe = new ActionExe(combatEngine, effectResolver, grid, keywordResolver);

        List<Combatant> combatants = new ArrayList<>();

        for (CombatantSetup setup : combatantSetups)
        {
            Combatant combatant = setup.createCombatant();
            combatants.add(combatant);

            double angle = 2.0 * Math.PI * setup.teamIndex() / teamCount;
            int anchorX = (int) Math.round(grid.getWidth() / 2.0 + 7.0 * Math.cos(angle));
            int anchorY = (int) Math.round(grid.getHeight() / 2.0 + 7.0 * Math.sin(angle));

            placeCombatant(grid, combatant, anchorX, anchorY);
        }

        CombatAI ai = new CombatAI(grid, actionExe, seed);
        EncounterBuilder encounter = new EncounterBuilder(
            combatants,
            availableActions,
            ai,
            grid,
            100
        );

        return encounter.run();
    }

    private static List<CombatantSetup> readCombatantSetups(Scanner scanner, List<ActionDefinition> availableActions)
    {
        int teamCount = readPositiveInteger(scanner, "Number of teams", 2);

        while (teamCount < 2)
        {
            System.out.println("An encounter requires at least two teams.");
            teamCount = readPositiveInteger(scanner, "Number of teams", 2);
        }

        List<CombatantSetup> setups = new ArrayList<>();
        Set<String> teamNames = new HashSet<>();

        for (int teamIndex = 0; teamIndex < teamCount; teamIndex++)
        {
            String teamName = readUniqueTeamName(scanner, teamIndex, teamNames);
            teamNames.add(teamName.toLowerCase(Locale.ROOT));

            int combatantCount = readPositiveInteger(
                scanner,
                "Number of combatants on " + teamName,
                1
            );

            for (int combatantIndex = 0; combatantIndex < combatantCount; combatantIndex++)
            {
                setups.add(readCombatantSetup(
                    scanner,
                    teamName,
                    teamIndex,
                    combatantIndex,
                    availableActions
                ));
            }
        }

        return List.copyOf(setups);
    }

    private static String readUniqueTeamName(Scanner scanner, int teamIndex, Set<String> usedTeamNames)
    {
        int displayIndex = teamIndex + 1;

        while (true)
        {
            String teamName = readText(scanner, "Team " + displayIndex + " name", "Team " + displayIndex);

            if (!usedTeamNames.contains(teamName.toLowerCase(Locale.ROOT)))
            {
                return teamName;
            }

            System.out.println("Team names must be unique.");
        }
    }

    private static CombatantSetup readCombatantSetup(
        Scanner scanner,
        String teamName,
        int teamIndex,
        int combatantIndex,
        List<ActionDefinition> availableActions
    )
    {
        int displayIndex = combatantIndex + 1;
        String defaultName = teamName + " " + displayIndex;
        String name = readText(scanner, "Combatant name", defaultName);
        String equippedWeaponId = readWeaponId(scanner, name, availableActions);
        int hitPoints = readPositiveInteger(scanner, name + " HP", 6);
        int armorClass = readPositiveInteger(scanner, name + " AC", 1);
        int initiative = readInteger(scanner, name + " initiative", 10);
        int naturalRange = readPositiveInteger(scanner, name + " natural range (feet)", 5);
        CreatureSize size = readEnum(
            scanner,
            name + " size",
            CreatureSize.class,
            CreatureSize.MEDIUM
        );
        CreatureWeight weight = readEnum(
            scanner,
            name + " weight",
            CreatureWeight.class,
            CreatureWeight.MEDIUM
        );
        Map<Attribute, Integer> attributes = new EnumMap<>(Attribute.class);

        for (Attribute attribute : Attribute.values())
        {
            attributes.put(
                attribute,
                readPositiveInteger(scanner, name + " " + attribute, 10)
            );
        }

        CreaturePhysicality physicality = new CreaturePhysicality(size, weight);

        return new CombatantSetup(
            name,
            teamName,
            teamIndex,
            hitPoints,
            armorClass,
            initiative,
            naturalRange,
            equippedWeaponId,
            physicality,
            attributes
        );
    }

    private static String readWeaponId(Scanner scanner, String combatantName, List<ActionDefinition> availableActions)
    {
        List<ActionDefinition> weapons = availableActions.stream()
            .filter(action -> action.tags().contains("weapon"))
            .toList();
        ActionDefinition defaultWeapon = null;
        StringBuilder options = new StringBuilder("(");

        for (int index = 0; index < weapons.size(); index++)
        {
            ActionDefinition weapon = weapons.get(index);

            if (weapon.id().equals(Combatant.DEFAULT_EQUIPPED_WEAPON_ID))
            {
                defaultWeapon = weapon;
            }

            if (index > 0)
            {
                options.append(", ");
            }

            options.append(weapon.name());
        }

        if (defaultWeapon == null)
        {
            throw new IllegalStateException("The default equipped weapon is missing from the action library.");
        }

        options.append(")");

        while (true)
        {
            System.out.print(
                combatantName
                + " equipped weapon "
                + options
                + " ["
                + defaultWeapon.name()
                + "]: "
            );
            String input = scanner.nextLine().trim();

            if (input.isEmpty())
            {
                return defaultWeapon.id();
            }

            for (ActionDefinition weapon : weapons)
            {
                if (weapon.id().equalsIgnoreCase(input) || weapon.name().equalsIgnoreCase(input))
                {
                    return weapon.id();
                }
            }

            System.out.println("Choose one of the listed weapons.");
        }
    }

    private static void placeCombatant(Grid grid, Combatant combatant, int anchorX, int anchorY)
    {
        int maximumRadius = Math.max(grid.getWidth(), grid.getHeight());
        int maximumX = grid.getWidth() - combatant.getSize().getWidthInSquares();
        int maximumY = grid.getHeight() - combatant.getSize().getHeightInSquares();

        for (int radius = 0; radius <= maximumRadius; radius++)
        {
            int firstX = Math.max(0, anchorX - radius);
            int lastX = Math.min(maximumX, anchorX + radius);
            int firstY = Math.max(0, anchorY - radius);
            int lastY = Math.min(maximumY, anchorY + radius);

            for (int y = firstY; y <= lastY; y++)
            {
                for (int x = firstX; x <= lastX; x++)
                {
                    if (Math.max(Math.abs(anchorX - x), Math.abs(anchorY - y)) != radius)
                    {
                        continue;
                    }

                    if (grid.placeCombatant(combatant, new Position(x, y)))
                    {
                        return;
                    }
                }
            }
        }

        throw new IllegalStateException(
            "Could not place " + combatant.getName()
            + " on the 20-by-20 grid. Reduce the number or size of combatants."
        );
    }

    private static Set<String> getTeamNames(List<CombatantSetup> setups)
    {
        Set<String> teamNames = new HashSet<>();

        for (CombatantSetup setup : setups)
        {
            teamNames.add(setup.team());
        }

        return Set.copyOf(teamNames);
    }

    private static int readPositiveInteger(Scanner scanner, String prompt, int defaultValue)
    {
        while (true)
        {
            System.out.print(prompt + " [" + defaultValue + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty())
            {
                return defaultValue;
            }

            int value;

            try
            {
                value = Integer.parseInt(input);
            }
            catch (NumberFormatException exception)
            {
                System.out.println("Enter a whole number greater than zero.");
                continue;
            }

            if (value > 0)
            {
                return value;
            }

            System.out.println("Enter a whole number greater than zero.");
        }
    }

    private static boolean readBoolean(Scanner scanner, String prompt, boolean defaultValue)
    {
        String defaultChoice;

        if (defaultValue)
        {
            defaultChoice = "Y/n";
        }
        else
        {
            defaultChoice = "y/N";
        }

        while (true)
        {
            System.out.print(prompt + " [" + defaultChoice + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty())
            {
                return defaultValue;
            }

            if (input.equalsIgnoreCase("y") || input.equalsIgnoreCase("yes"))
            {
                return true;
            }

            if (input.equalsIgnoreCase("n") || input.equalsIgnoreCase("no"))
            {
                return false;
            }

            System.out.println("Enter yes or no.");
        }
    }

    private static int readInteger(Scanner scanner, String prompt, int defaultValue)
    {
        while (true)
        {
            System.out.print(prompt + " [" + defaultValue + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty())
            {
                return defaultValue;
            }

            try
            {
                return Integer.parseInt(input);
            }
            catch (NumberFormatException exception)
            {
                System.out.println("Enter a whole number.");
            }
        }
    }

    private static String readText(Scanner scanner, String prompt, String defaultValue)
    {
        System.out.print(prompt + " [" + defaultValue + "]: ");
        String input = scanner.nextLine().trim();

        if (input.isEmpty())
        {
            return defaultValue;
        }

        return input;
    }

    private static <T extends Enum<T>> T readEnum(Scanner scanner, String prompt, Class<T> enumType, T defaultValue)
    {
        while (true)
        {
            System.out.print(prompt + " " + enumOptions(enumType) + " [" + defaultValue + "]: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty())
            {
                return defaultValue;
            }

            try
            {
                return Enum.valueOf(enumType, input.toUpperCase(Locale.ROOT));
            }
            catch (IllegalArgumentException exception)
            {
                System.out.println("Choose one of the listed values.");
            }
        }
    }

    private static <T extends Enum<T>> String enumOptions(Class<T> enumType)
    {
        StringBuilder options = new StringBuilder("(");
        T[] values = enumType.getEnumConstants();

        for (int index = 0; index < values.length; index++)
        {
            if (index > 0)
            {
                options.append(", ");
            }

            options.append(values[index].name());
        }

        options.append(")");
        return options.toString();
    }

    private record CombatantSetup(
        String name,
        String team,
        int teamIndex,
        int hitPoints,
        int armorClass,
        int initiative,
        int naturalRange,
        String equippedWeaponId,
        CreaturePhysicality physicality,
        Map<Attribute, Integer> attributes
    )
    {
        private CombatantSetup
        {
            attributes = Map.copyOf(attributes);
        }

        private Combatant createCombatant()
        {
            Combatant combatant = new Combatant(name, hitPoints, armorClass);
            combatant.setTeam(team);
            combatant.setInitiative(initiative);
            combatant.setNaturalRange(naturalRange);
            combatant.setEquippedWeaponId(equippedWeaponId);
            combatant.setPhysicality(physicality);

            for (Map.Entry<Attribute, Integer> entry : attributes.entrySet())
            {
                combatant.getAttributes().setScore(entry.getKey(), entry.getValue());
            }

            return combatant;
        }
    }
}