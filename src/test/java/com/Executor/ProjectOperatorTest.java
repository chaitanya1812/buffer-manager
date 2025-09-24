package com.Executor;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;

public class ProjectOperatorTest {

    private Operator scanOperatorMock;
    private List<Integer> columnsToProject;
    private ProjectOperator projectOperator;

    @BeforeEach
    public void setUp() {
        scanOperatorMock = new Operator() {
            private int callCount = 0;
            private final List<CommonRow> rows = Arrays.asList(
                new MovieRow("1".getBytes(), "Avatar".getBytes()),
                new MovieRow("2".getBytes(), "Inception".getBytes())
            );

            @Override
            public void open() {
                callCount = 0;
            }

            @Override
            public CommonRow next() {
                if (callCount < rows.size()) {
                    return rows.get(callCount++);
                }
                return null;
            }

            @Override
            public void close() {
            }
        };

        columnsToProject = Arrays.asList(0); 

        projectOperator = new ProjectOperator(scanOperatorMock, columnsToProject);
    }

    @Test
    public void testProjectOperatorOpenClose() {
        projectOperator.open();
        projectOperator.close();
    }

    @Test
    public void testProjectOperatorNext() {
        projectOperator.open();
        
        CommonRow row = projectOperator.next();
        assertNotNull(row, "Row should not be null");
        assertTrue(row instanceof MovieRow, "Row should be a MovieRow");

        MovieRow movieRow = (MovieRow) row;
        assertEquals("1", new String(movieRow.getColumnBytesByIndex(0)), "Movie ID should be '1'");

        row = projectOperator.next();
        assertNotNull(row, "Row should not be null");
        movieRow = (MovieRow) row;
        assertEquals("2", new String(movieRow.getColumnBytesByIndex(0)), "Movie ID should be '2'");

        row = projectOperator.next();
        assertNull(row, "No more rows should be returned");

        projectOperator.close();
    }
}
