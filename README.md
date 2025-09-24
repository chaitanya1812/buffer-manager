Database Engine Components – Buffer Manager, B+ Tree Index, Query Executor

Designed and implemented a Buffer Manager to simulate in-memory caching for database pages, supporting page retrieval, eviction (LRU policy), pinning/unpinning, and dirty page writes to disk.

Built a B+ Tree Index on top of the buffer manager to support insertions, point queries, and range queries, with a catalog for metadata management. Optimized index access through efficient traversal and integration with the buffer manager.

Developed a SQL-style Query Executor supporting selections, projections, and joins (Block Nested Loop), operating on datasets with Movies, WorkedOn, and People tables.

Implemented a pull-based iterator execution model (open, next, close) to support pipelined query processing and materialization of intermediate results for controlled memory usage.

Covers database internals including storage management, indexing structures, and query processing operators, simulating the execution flow of a real DBMS.
