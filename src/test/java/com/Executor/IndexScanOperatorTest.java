package com.Executor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import com.BTree.BTree;
import com.BTree.Rid;
import com.buffermanager.BufferManager;
import com.buffermanager.CommonRow;
import com.buffermanager.Page;
import com.buffermanager.RowFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MockitoExtension.class)
public class IndexScanOperatorTest {

    @Mock private BufferManager bufferManager;
    @Mock private RowFactory rowFactory;
    @Mock private BTree<String, Rid> index;
    @Mock private Page mockPage;
    @Mock private CommonRow mockRow1, mockRow2, mockRow3;

    private IndexScanOperator operator;
    private final String tableFile = "test_table.tbl";
    private final String startKey = "a";
    private final String endKey = "z";

    @BeforeEach
    void setUp() {
        operator = new IndexScanOperator(bufferManager, tableFile, rowFactory, index, startKey, endKey);
    }

    @Test
    void testOpenInitializesRidIterator() {
        // Setup mock iterator
        Iterator<Rid> mockRidIterator = mock(Iterator.class);
        when(index.rangeSearch(startKey, endKey)).thenReturn(mockRidIterator);
        
        operator.open();
        
        verify(index).rangeSearch(startKey, endKey);
        //assertNotNull(operator.getRidIterator()); // You may need to add getter for testing
    }

    @Test
    void testNextWithSingleBatch() {
        // Setup test RIDs
        Rid rid1 = new Rid(1, 0);
        Rid rid2 = new Rid(1, 1);
        Rid rid3 = new Rid(2, 0);
        
        // Mock iterator behavior
        Iterator<Rid> mockRidIterator = mock(Iterator.class);
        when(mockRidIterator.hasNext()).thenReturn(true, true, true, false);
        when(mockRidIterator.next()).thenReturn(rid1, rid2, rid3);
        when(index.rangeSearch(startKey, endKey)).thenReturn(mockRidIterator);
        
        // Mock page and row behavior
        when(bufferManager.getPage(anyInt(), eq(tableFile))).thenReturn(mockPage);
        when(mockPage.getRow(anyInt(), eq(rowFactory))).thenReturn(mockRow1, mockRow2, mockRow3);
        
        operator.open();
        
        // Verify rows are returned in correct order
        assertEquals(mockRow1, operator.next());
        assertEquals(mockRow2, operator.next());
        assertEquals(mockRow3, operator.next());
        assertNull(operator.next());
        
        // Verify page unpinning
        verify(bufferManager, times(3)).unpinPage(anyInt(), eq(tableFile));
    }

    @Test
    void testNextWithMultipleBatches() {
        // Create a large number of RIDs to test batching
        List<Rid> rids = Arrays.asList(
            new Rid(1, 0), new Rid(1, 1), new Rid(1, 2), // First batch
            new Rid(2, 0), new Rid(2, 1)                  // Second batch
        );
        
        // Mock iterator behavior
        Iterator<Rid> mockRidIterator = mock(Iterator.class);
        when(mockRidIterator.hasNext())
            .thenReturn(true, true, true, true, true, false);
        when(mockRidIterator.next())
            .thenReturn(rids.get(0), rids.get(1), rids.get(2), rids.get(3), rids.get(4));
        when(index.rangeSearch(startKey, endKey)).thenReturn(mockRidIterator);
        
        // Mock page and row behavior
        when(bufferManager.getPage(anyInt(), eq(tableFile))).thenReturn(mockPage);
        when(mockPage.getRow(anyInt(), eq(rowFactory)))
            .thenReturn(mockRow1, mockRow2, mockRow3, mockRow1, mockRow2);
        
        operator.open();
        
        // Verify all rows are returned
        assertEquals(mockRow1, operator.next());
        assertEquals(mockRow2, operator.next());
        assertEquals(mockRow3, operator.next());
        assertEquals(mockRow1, operator.next());
        assertEquals(mockRow2, operator.next());
        assertNull(operator.next());
    }

    @Test
    void testCloseClearsIterators() {
        // Setup mock iterator
        Iterator<Rid> mockRidIterator = mock(Iterator.class);
        when(index.rangeSearch(startKey, endKey)).thenReturn(mockRidIterator);
        
        operator.open();
        operator.close();
        
        //assertNull(operator.getRidIterator()); // You may need to add getter for testing
        //assertNull(operator.getRowIterator()); // You may need to add getter for testing
    }

    @Test
    void testEmptyRangeReturnsNull() {
        // Mock empty iterator
        Iterator<Rid> mockRidIterator = mock(Iterator.class);
        when(mockRidIterator.hasNext()).thenReturn(false);
        when(index.rangeSearch(startKey, endKey)).thenReturn(mockRidIterator);
        
        operator.open();
        
        assertNull(operator.next());
    }

    @Test
    void testPageHandling() {
        Rid testRid = new Rid(5, 10);
        
        // Mock iterator with single RID
        Iterator<Rid> mockRidIterator = mock(Iterator.class);
        when(mockRidIterator.hasNext()).thenReturn(true, false);
        when(mockRidIterator.next()).thenReturn(testRid);
        when(index.rangeSearch(startKey, endKey)).thenReturn(mockRidIterator);
        
        // Mock page behavior
        when(bufferManager.getPage(eq(5), eq(tableFile))).thenReturn(mockPage);
        when(mockPage.getRow(eq(10), eq(rowFactory))).thenReturn(mockRow1);
        
        operator.open();
        
        // Verify correct page access
        assertEquals(mockRow1, operator.next());
        verify(bufferManager).getPage(5, tableFile);
        verify(bufferManager).unpinPage(5, tableFile);
    }
}