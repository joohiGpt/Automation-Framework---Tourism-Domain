# Erail Automation Framework (Maven, Selenium, TestNG, ExtentReports)

## Overview
This project contains a Page Object Model based Selenium automation framework (Java + Maven)
that implements the requested use cases for https://erail.in/.

Features:
- Page Object Model structure
- Excel read/write using Apache POI
- ExtentReports generation
- WebDriverManager for driver binaries
- TestNG test runner

## How to run
1. Install JDK 11+ and Maven.
2. Unzip the project and open it in an IDE (IntelliJ/Eclipse) or terminal.
3. From project root run:
   ```
   mvn clean test
   ```
4. After run, Extent report will be generated under `test-output/ExtentReports/`.

## Notes / Adjustments
- The framework tries to interact with era il elements; depending on site changes you may need to adjust locators in `HomePage.java`.
- Sample expected Excel file is provided at `data/expected_stations.xlsx`.
- The test writes dropdown station values into `data/actual_stations.xlsx` and compares them to expected list.

