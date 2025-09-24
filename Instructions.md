## Lab 2 Instructions
## Requirements
- Java ( Java 17 or higher)
- Maven - project management tool
- JUnit for Unit-tests.
- xchart for plotting
- Dataset files placed in the project's data/ directory

Make sure these requirements are installed and configured to the IDE of your choice. Any IDE specific details provided are for VS code.
## How to Run
1) Navigate to project root directory.
2) Make sure the pom.xml file is configured properly. It should include the dependency junit-jupiter,i.e `JUnit 5`, version used for this project is 5.8.2 and xchart for plotting
3) Use the following command to compile the project:

```sh
mvn clean compile
```

4) To execute a Correctness tests `<class-name>` run: 
```
java -cp target/classes com.BTreeTest.<class-name>
```
Also, `com.BTreeTest` is our package name.
    
    To run each test cases
    ```
    java -cp target/classes com.BTreeTest.TestC1_TitleIndexTest
    java -cp target/classes com.BTreeTest.TestC2_IdIndexTest
    java -cp target/classes com.BTreeTest.TestC3_SearchIndexTest
    java -cp target/classes com.BTreeTest.TestC4_SearchRangeTest
    ``` 

5) To run performance test use the following command.

```
java -cp target/classes com.BTree.PerformanceTest
```

**Note** Initially `output/perf_test` is empty. After a successfull execution, output datafile and indexfiles can be reused but if new input file is to be used to build a new datafile and indexfiles, previous datafile and indexfiles have to be removed.

6) To run Unit tests:
```
mvn test                         # Run all tests
mvn -Dtest=TestClass test        # Run a specific test class
```
This command compiles and runs testcases. If a testcase fails, corresponding message for that testcase is displayed.

7) To run the custom queries to Test Movie ID's
    - If you want to run your own tsv file Place your in the project's data/ directory and update the path in the line number 24 in create_movieid_index_test class and run it by using below command.
        ```
        java -cp target/classes com.BTree.create_movieid_index_test
        ```
    - Now you can see one datafile and one index file is being created in the output folder.
    - You can copy the datafile path and index file path and update them in the catalog at line 24 for datafile and in line 33 for index file.
    - Now you can run the query_on_movieid_index_test and query_on_title_index_test to get the search and range query queries.

## Running Testcases
- VS code install **Java Extension Pack** from extensions.
- Open the **Testing View**, click the play button next to Test classes or Individual test methods to run the particular test.

################################################################################################################################

## Lab 1 Instructions
## Requirements
- Java ( Java 17 or higher)
- Maven - project management tool
- JUnit for Unit-tests.

Make sure these requirements are installed and configured to the IDE of your choice. Any IDE specific details provided are for VS code.
## How to Run
1) Navigate to project root directory.
2) Make sure the pom.xml file is configured properly. It should include the dependency junit-jupiter,i.e `JUnit 5`, version used for this project is 5.8.2.
3) Use the following command to compile the project:

```sh
mvn compile
```
4) To execute a class `<class-name>` run:
```
java -cp target/classes com.buffermanager.<class-name>
```
Also, `com.buffermanager` is our package name.

5) To run testcases use:
```
mvn test                         # Run all tests
mvn -Dtest=TestClass test        # Run a specific test class
mvn -Dtest=TestClass#method test # Run a specific test method
```
This command compiles and runs testcases. If a testcase fails, corresponding message for that testcase is displayed.

## Executing Queries
Buffer size, `buffer-size` can be given as user input from command line using following command:
```
java -cp target/classes com.buffermanager.Utilities <buffer-size>
```

The above command loads the dataset mentioned in `INPUT_DATA_FILE_PATH` (in Utilities.java). Output database(binary file) is stored at /output/ folder.

Available functionality:

For a Buffermanager object `bf`, a page object `pg`, a row object `rw` the following functionality is available:
- Create a page in buffermanager -> `bf.createPage()`: returns a new page ( Page object).
- Retreive a page -> `bf.getPage()`: takes `pageId` as input and retreives a page from disk or bufferemanager and returns it ( Page object).
- To retreive latest created page(the AppendPage) -> `bf.getAppendPage()`: returns the latest page added to buffermanager. Before creating a page the caller can check if the append page is full or not and can insert rows accordingly. 
- Unpin a page from buffermanager -> `bf.unpinPage()`: takes `pageId` as input and unpins it in buffermanager if page is present in buffermanager.
- Insert row into a page -> `pg.insertRow()`: takes row object as input and appends it to a page `pg` if page is not full.
- Check if a page is full -> `pg.isFull()`: returns `True` if page is full and `False` otherwise.
- Get a page id -> `pg.getPid()`: returns page id as integer.
- create a row object with constructor -> `Row()`: takes `movieId`, `title` as byte array.

### Running custom queries
- Custom queries can be added to `Utilities.java`
- To add dataset to buffermanager and buffermanager database, add `<cutom_dataset>.tsv` to `/data/` folder.
Modify the `INPUT_DATA_FILE_PATH` in `Utilities.java`, like `data/<custom_dataset>.tsv`. A dataset is already included witht this project.
- Add custom queries at the end of `main` method in `Utilities.class` .
- Compile & execute using following commands:
```
mvn compile
```
```
java -cp target/classes com.buffermanager.Utilities <buffer-size>
```
 Give required buffersize as `<buffer-size>` while executing command.

 At this point buffermanager with required buffersize shld be created.

 ## Running Testcases
 - VS code install **Java Extension Pack** from extensions.
 - Open the **Testing View**, click the play button next to Test classes or Individual test methods to run the particular test.