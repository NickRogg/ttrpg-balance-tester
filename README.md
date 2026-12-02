# TTRPG Combat Balance Tester

A Java application for configuring tabletop role-playing game combatants and simulating encounters to compare combat outcomes and weapon performance. It includes a Swing interface and an interactive command-line mode.

## Requirements

- JDK 25
- Apache Maven 3.9 or later
- A desktop environment to use the Swing interface

The project uses Jackson Databind to load action and weapon-keyword definitions from JSON, and JUnit 5 for tests. Maven resolves these dependencies from the `pom.xml`.

## Setup and test

Clone the repository and enter the project directory:

```text
git clone https://github.com/NickRogg/ttrpg-balance-tester.git
cd ttrpg-balance-tester
mvn clean test
```

## Run

Start the Swing simulator:

cd ttrpg-balance-tester
mvn clean package
mvn exec:java "-Dexec.mainClass=com.github.nickrogg.Main"

Start the interactive command-line simulator:

cd ttrpg-balance-tester
mvn clean package
mvn exec:java "-Dexec.mainClass=com.github.nickrogg.Main" "-Dexec.args=--cli"

The CLI asks for simulation count, execution mode, team and combatant counts, and each combatant's equipment and statistics. In the Swing interface, edit the combatant table, set simulation and generation counts, choose parallel or sequential execution, and select **Run simulations**.

The JSON action catalog is `src/main/resources/actions.json`; weapon keyword definitions are in `src/main/resources/weaponKeywords.json`. Generation 0 is the configured-weapon baseline. Additional Swing generations can randomize weapon assignments from the catalog.

## Repository

https://github.com/NickRogg/ttrpg-balance-tester
