## Follow these commands to load csv files to database.
### Assuming preprocess is done and use the cleaned csv files after preprocess or mentioned in `data_files` to load postgress

firt update
- open [sql_script](/data/load_data.sql)

- update the file paths of correct/cleaned csv files in the sql_script. 
- update the database name in 1st two commands if use wish.

### load data: 

- now open terminal and run:

  `psql -f <full_path_to/data/load_data.sql>;`


or 

- login to `psql` in terminal and copy paste the sql script, click enter.



** After loading data, update the connection in [test_file](src/main/java/com/Executor/psql.java) for the correctness tests to work smoothly connecting with postgres.