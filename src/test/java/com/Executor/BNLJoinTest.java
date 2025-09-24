package com.Executor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.CommonRow;
import com.buffermanager.Page;
import com.buffermanager.RowFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
//@ExtendWith(MockitoExtension.class)

class BNLJoinTest {

    @Mock private Operator leftOperator;
    @Mock private Operator rightOperator;
    @Mock private BufferManagerImpl bufferManager;
    @Mock private RowFactory leftRowFactory;
    @Mock private RowFactory rightRowFactory;
    @Mock private Page mockPage;
    
    private BNLJoin bnlJoin;
    private final int leftJoinCol = 0;
    private final int rightJoinCol = 1;
    private final String tempFileName = "temp_join_file";

    @BeforeEach
    void setUp() {
        //MockitoAnnotations.openMocks(this);
        //when(bufferManager.bufferSize).thenReturn(10);
        bufferManager = new BufferManagerImpl(10); // Initialize with a buffer size of 10
        bnlJoin = new BNLJoin(leftOperator, rightOperator, leftJoinCol, rightJoinCol, 
                             bufferManager, leftRowFactory, rightRowFactory, tempFileName);
    }

    @Test
    void testOpenInitializesOperators() {
        bnlJoin.open();
        
        verify(leftOperator).open();
        verify(rightOperator).open();

    }

    @Test
    void testCloseCleansUpResources() {
        bnlJoin.open();
        bnlJoin.close();
        
        verify(leftOperator).close();
        verify(rightOperator).close();
        // Should also verify buffer manager cleanup, but need to set up test state first
    }

    @Test
    void testNextWithEmptyInputsReturnsNull() {
        bnlJoin.open();
        when(leftOperator.next()).thenReturn(null); // Left input is empty
        
        assertNull(bnlJoin.next());
    }

    @Test
    void testSimpleJoin() {
        // Setup test data
        byte[] matchingKey = "key".getBytes();
        CommonRow leftRow = createMockRow(matchingKey, "left_data".getBytes());
        CommonRow rightRow = createMockRow("other".getBytes(), matchingKey);
        CommonRow expectedJoinResult = createMockRow(matchingKey, "left_data".getBytes(), "other".getBytes(), matchingKey);
        
        // Mock page behavior
        when(bufferManager.createPage(tempFileName)).thenReturn(mockPage);
        when(mockPage.insertRow(any())).thenReturn(0); // rowId 0
        when(mockPage.getRow(0, leftRowFactory)).thenReturn(leftRow);
        when(mockPage.isFull(any())).thenReturn(false);
        
        // Mock operator behavior
        when(leftOperator.next())
            .thenReturn(leftRow)  // First row
            .thenReturn(null);    // Then no more rows
        when(rightOperator.next())
            .thenReturn(rightRow) // First row
            .thenReturn(null);   // Then no more rows
        
        bnlJoin.open();
        
        // Verify the joined row
        CommonRow result = bnlJoin.next();
        assertNotNull(result);
        assertArrayEquals( expectedJoinResult.getColumns().toArray(new byte[0][]),result.getColumns().toArray(new byte[0][]));        
        // Verify no more results
        assertNull(bnlJoin.next());
    }

    @Test
    void testMultipleMatches() {
        // Setup test data
        byte[] matchingKey = "key".getBytes();
        CommonRow leftRow1 = createMockRow(matchingKey, "left1".getBytes());
        CommonRow leftRow2 = createMockRow(matchingKey, "left2".getBytes());
        CommonRow rightRow = createMockRow("other".getBytes(), matchingKey);
        
        // Mock page behavior
        when(bufferManager.createPage(tempFileName)).thenReturn(mockPage);
        when(mockPage.insertRow(any())).thenReturn(0, 1); // rowId 0 and 1
        when(mockPage.getRow(0, leftRowFactory)).thenReturn(leftRow1);
        when(mockPage.getRow(1, leftRowFactory)).thenReturn(leftRow2);
        when(mockPage.isFull(any())).thenReturn(false);
        
        // Mock operator behavior
        when(leftOperator.next())
            .thenReturn(leftRow1)
            .thenReturn(leftRow2)
            .thenReturn(null);
        when(rightOperator.next())
            .thenReturn(rightRow)
            .thenReturn(null);
        
        bnlJoin.open();
        
        // First match
        CommonRow result1 = bnlJoin.next();
        assertNotNull(result1);
        assertArrayEquals(
            leftRow1.concat(rightRow).getColumns().toArray(new byte[0][]),
            result1.getColumns().toArray(new byte[0][])
        );        
        // Second match
        CommonRow result2 = bnlJoin.next();
        assertNotNull(result2);
        assertArrayEquals(
            leftRow2.concat(rightRow).getColumns().toArray(new byte[0][]),
            result2.getColumns().toArray(new byte[0][])
        );        
        // No more results
        assertNull(bnlJoin.next());
    }

    @Test
    void testBlockLoading() {
        // Setup a case where we need multiple blocks
        when(bufferManager.bufferSize).thenReturn(4); // Small buffer for testing
        
        // Create test data
        byte[] key1 = "key1".getBytes();
        byte[] key2 = "key2".getBytes();
        CommonRow leftRow1 = createMockRow(key1, "left1".getBytes());
        CommonRow leftRow2 = createMockRow(key2, "left2".getBytes());
        CommonRow leftRow3 = createMockRow(key1, "left3".getBytes());
        
        CommonRow rightRow1 = createMockRow("other1".getBytes(), key1);
        CommonRow rightRow2 = createMockRow("other2".getBytes(), key2);
        
        // Mock pages
        Page page1 = mock(Page.class);
        Page page2 = mock(Page.class);
        when(bufferManager.createPage(tempFileName)).thenReturn(page1, page2);
        when(page1.insertRow(any())).thenReturn(0);
        when(page2.insertRow(any())).thenReturn(0);
        when(page1.getRow(0, leftRowFactory)).thenReturn(leftRow1);
        when(page2.getRow(0, leftRowFactory)).thenReturn(leftRow2);
        when(page1.isFull(any())).thenReturn(false);
        when(page2.isFull(any())).thenReturn(false);
        
        // Mock operators
        when(leftOperator.next())
            .thenReturn(leftRow1)
            .thenReturn(leftRow2)
            .thenReturn(leftRow3)
            .thenReturn(null);
        when(rightOperator.next())
            .thenReturn(rightRow1)
            .thenReturn(rightRow2)
            .thenReturn(null);
        
        bnlJoin = new BNLJoin(leftOperator, rightOperator, leftJoinCol, rightJoinCol, 
                             bufferManager, leftRowFactory, rightRowFactory, tempFileName);
        bnlJoin.open();
        
        // Verify results - order depends on implementation
        List<CommonRow> results = new ArrayList<>();
        CommonRow row;
        while ((row = bnlJoin.next()) != null) {
            results.add(row);
        }
        
        assertEquals(3, results.size()); // left1+right1, left2+right2, left3+right1
    }

    @Test
    void testNoMatches() {
        CommonRow leftRow = createMockRow("left_key".getBytes(), "left_data".getBytes());
        CommonRow rightRow = createMockRow("right_data".getBytes(), "right_key".getBytes());
        
        when(bufferManager.createPage(tempFileName)).thenReturn(mockPage);
        when(mockPage.insertRow(any())).thenReturn(0);
        when(mockPage.getRow(0, leftRowFactory)).thenReturn(leftRow);
        when(mockPage.isFull(any())).thenReturn(false);
        
        when(leftOperator.next())
            .thenReturn(leftRow)
            .thenReturn(null);
        when(rightOperator.next())
            .thenReturn(rightRow)
            .thenReturn(null);
        
        bnlJoin.open();
        
        assertNull(bnlJoin.next()); // No matches expected
    }

    @Test
    void testRightIteratorBehavior() {
        CommonRow rightRow1 = createMockRow("data1".getBytes(), "key1".getBytes());
        CommonRow rightRow2 = createMockRow("data2".getBytes(), "key2".getBytes());
        
        when(rightOperator.next())
            .thenReturn(rightRow1)
            .thenReturn(rightRow2)
            .thenReturn(null);
        
        bnlJoin.open(); // This will create the right iterator
        
        // Need to access the right iterator indirectly through next() calls
        when(leftOperator.next()).thenReturn(null); // Empty left to force iterator use
        
        // The test is a bit indirect here - we're mainly verifying the RightIterator works
        // through the BNLJoin's behavior
        assertNull(bnlJoin.next());
        
        // Verify right operator was called twice (for both rows)
        verify(rightOperator, times(2)).next();
    }

    private CommonRow createMockRow(byte[]... columns) {
        CommonRow row = mock(CommonRow.class);
        when(row.getColumns()).thenReturn(Arrays.asList(columns));
        when(row.getNumColumns()).thenReturn(columns.length);
        when(row.getColumnBytesByIndex(anyInt())).thenAnswer(inv -> {
            int index = inv.getArgument(0);
            return columns[index];
        });
        
        // Mock concat behavior
        when(row.concat(any())).thenAnswer(inv -> {
            CommonRow other = inv.getArgument(0);
            List<byte[]> combined = new ArrayList<>();
            combined.addAll(row.getColumns());
            combined.addAll(other.getColumns());
            return createMockRow(combined.toArray(new byte[0][]));
        });
        
        return row;
    }
}