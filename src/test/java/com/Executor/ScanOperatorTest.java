package com.Executor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.buffermanager.BufferManager;
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;
import com.buffermanager.Page;
import com.buffermanager.PageImpl;
import com.buffermanager.RowFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScanOperatorTest {

    @Mock
    private BufferManager bufferManager;

    @Mock
    private PageImpl page;

    @Mock
    private CommonRow commonRow;

    @Mock
    private MovieRow movieRow;

    @Mock
    private RowFactory rowFactory;

    private ScanOperator scanOperator;
    private final String testFilePath = "output/datafile_30-03-2025_18_10_27";

    @BeforeEach
    void setUp() {
        scanOperator = new ScanOperator(bufferManager, testFilePath);
        when(RowFactory.getRfFromFileName(testFilePath)).thenReturn(rowFactory);
    }

    @Test
    void constructor_ShouldInitializeWithGivenValues() {
        assertNotNull(scanOperator);
    }

    @Test
    void open_ShouldInitializeStateCorrectly() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(page.getRowCount()).thenReturn(5);

        scanOperator.open();

        // Verify behavior through method calls
        assertDoesNotThrow(() -> scanOperator.next());
    }

    @Test
    void open_ShouldThrowWhenPageNotFound() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(null);

        assertThrows(RuntimeException.class, () -> scanOperator.open());
    }

    @Test
    void next_ShouldThrowWhenNotOpen() {
        assertThrows(IllegalStateException.class, () -> scanOperator.next());
    }

    @Test
    void next_ShouldReturnRowsInSequence() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(page.getRowCount()).thenReturn(2);
        when(page.getRow(0, rowFactory)).thenReturn(movieRow);
        when(page.getRow(1, rowFactory)).thenReturn(commonRow);

        scanOperator.open();

        assertEquals(movieRow, scanOperator.next());
        assertEquals(commonRow, scanOperator.next());
        assertNull(scanOperator.next());
    }

    @Test
    void next_ShouldHandleNullRows() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(page.getRowCount()).thenReturn(2);
        when(page.getRow(0, rowFactory)).thenReturn(null);
        when(page.getRow(1, rowFactory)).thenReturn(movieRow);

        scanOperator.open();

        assertNull(scanOperator.next());
        assertEquals(movieRow, scanOperator.next());
        assertNull(scanOperator.next());
    }

    @Test
    void next_ShouldMoveToNextPageWhenCurrentPageExhausted() {
        PageImpl page2 = mock(PageImpl.class);
        
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(bufferManager.getPage(1, testFilePath)).thenReturn(page2);
        when(page.getRowCount()).thenReturn(1);
        when(page2.getRowCount()).thenReturn(1);
        when(page.getRow(0, rowFactory)).thenReturn(movieRow);
        when(page2.getRow(0, rowFactory)).thenReturn(commonRow);

        scanOperator.open();

        assertEquals(movieRow, scanOperator.next());
        verify(bufferManager).unpinPage(0, testFilePath);
        
        assertEquals(commonRow, scanOperator.next());
        verify(bufferManager).unpinPage(1, testFilePath);
        
        assertNull(scanOperator.next());
    }

    @Test
    void next_ShouldHandlePageLoadFailure() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(bufferManager.getPage(1, testFilePath)).thenThrow(new RuntimeException("Page not found"));
        when(page.getRowCount()).thenReturn(1);
        when(page.getRow(0, rowFactory)).thenReturn(movieRow);

        scanOperator.open();

        assertEquals(movieRow, scanOperator.next());
        assertNull(scanOperator.next());
    }

    @Test
    void close_ShouldUnpinCurrentPage() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(page.getRowCount()).thenReturn(1);

        scanOperator.open();
        scanOperator.close();

        verify(bufferManager).unpinPage(0, testFilePath);
    }

    @Test
    void close_ShouldHandleNullCurrentPage() {
        scanOperator.close(); // Should not throw
    }

    @Test
    void close_ShouldSetClosedState() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(page.getRowCount()).thenReturn(1);

        scanOperator.open();
        scanOperator.close();

        assertThrows(IllegalStateException.class, () -> scanOperator.next());
    }

    @Test
    void shouldMaintainStateBetweenOperations() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(page.getRowCount()).thenReturn(2);
        when(page.getRow(0, rowFactory)).thenReturn(movieRow);
        when(page.getRow(1, rowFactory)).thenReturn(commonRow);

        // First cycle
        scanOperator.open();
        assertEquals(movieRow, scanOperator.next());
        scanOperator.close();

        // Second cycle
        scanOperator.open();
        assertEquals(movieRow, scanOperator.next());
        assertEquals(commonRow, scanOperator.next());
        scanOperator.close();
    }

    @Test
    void integrationTest_ShouldMatchMainMethodBehavior() {
        when(bufferManager.getPage(0, testFilePath)).thenReturn(page);
        when(page.getRowCount()).thenReturn(1);
        when(page.getRow(0, rowFactory)).thenReturn(movieRow);
        when(movieRow.getMovieIdString()).thenReturn("tt123");
        when(movieRow.getMovieTitleString()).thenReturn("Test Movie");

        scanOperator.open();
        CommonRow rec = scanOperator.next();
        
        if (rec instanceof MovieRow) {
            MovieRow record = (MovieRow) rec;
            assertEquals("tt123", record.getMovieIdString());
            assertEquals("Test Movie", record.getMovieTitleString());
        }
        scanOperator.close();
    }
}