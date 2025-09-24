package com.Executor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.buffermanager.BufferManager;
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.function.Predicate;

@ExtendWith(MockitoExtension.class)
class SelectOperatorTest {

    @Mock
    private Operator childOperator;
    
    @Mock
    private BufferManager bufferManager;
    
    @Mock
    private CommonRow commonRow1, commonRow2;
    
    @Mock
    private MovieRow movieRow1, movieRow2;
    
    private SelectOperator selectOperator;

    // =============================================
    // Tests for SelectOperator class
    // =============================================

    @Test
    void constructor_ShouldInitializeFields() {
        Predicate<CommonRow> predicate = row -> true;
        SelectOperator operator = new SelectOperator(childOperator, predicate);
        
        assertNotNull(operator);
    }

    @Test
    void constructor_ShouldThrowWhenChildOperatorIsNull() {
        Predicate<CommonRow> predicate = row -> true;
        assertThrows(NullPointerException.class, 
            () -> new SelectOperator(null, predicate));
    }

    @Test
    void constructor_ShouldThrowWhenPredicateIsNull() {
        assertThrows(NullPointerException.class,
            () -> new SelectOperator(childOperator, null));
    }

    @Test
    void open_ShouldDelegateToChildOperator() {
        Predicate<CommonRow> predicate = row -> true;
        SelectOperator operator = new SelectOperator(childOperator, predicate);
        
        operator.open();
        verify(childOperator).open();
    }

    /*@Test
    void next_ShouldReturnMatchingRow() {
        when(childOperator.next())
            .thenReturn(commonRow1)
            .thenReturn(commonRow2);
            
        when(commonRow1.satisfiesCondition()).thenReturn(false);
        when(commonRow2.satisfiesCondition()).thenReturn(true);
        
        Predicate<CommonRow> predicate = row -> row.satisfiesCondition();
        SelectOperator operator = new SelectOperator(childOperator, predicate);
        
        assertEquals(commonRow2, operator.next());
    }*/

    @Test
    void next_ShouldReturnNullWhenNoMoreRows() {
        when(childOperator.next()).thenReturn(null);
        
        Predicate<CommonRow> predicate = row -> true;
        SelectOperator operator = new SelectOperator(childOperator, predicate);
        
        assertNull(operator.next());
    }

    @Test
    void close_ShouldDelegateToChildOperator() {
        Predicate<CommonRow> predicate = row -> true;
        SelectOperator operator = new SelectOperator(childOperator, predicate);
        
        operator.close();
        verify(childOperator).close();
    }
    @Test
    void testPredicate_ShouldFilterMoviesStartingWithA() {
        when(movieRow1.getMovieTitleString()).thenReturn("Avengers");
        when(movieRow2.getMovieTitleString()).thenReturn("Batman");
        
        Predicate<CommonRow> predicate = row -> {
            String title = ((MovieRow) row).getMovieTitleString();
            return title.startsWith("A");
        };
        
        assertTrue(predicate.test(movieRow1));
        assertFalse(predicate.test(movieRow2));
    }

    @Test
    void testSelectOperatorIntegration_ShouldFilterCorrectly() {
        ScanOperator scanOperator = mock(ScanOperator.class);
        when(scanOperator.next())
            .thenReturn(movieRow1)
            .thenReturn(movieRow2)
            .thenReturn(null);
            
        when(movieRow1.getMovieTitleString()).thenReturn("Ant-Man");
        when(movieRow2.getMovieTitleString()).thenReturn("Batman");
        
        Predicate<CommonRow> predicate = row -> {
            String title = ((MovieRow) row).getMovieTitleString();
            return title.startsWith("A");
        };
        
        SelectOperator operator = new SelectOperator(scanOperator, predicate);
        
        operator.open();
        CommonRow result = operator.next();
        assertNotNull(result);
        assertEquals("Ant-Man", ((MovieRow) result).getMovieTitleString());
        
        assertNull(operator.next());
        operator.close();
    }
}