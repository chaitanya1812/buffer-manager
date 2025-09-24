package com.Executor;
import com.buffermanager.BufferManager;
import com.buffermanager.CommonRow;
import com.buffermanager.Page;
import com.buffermanager.PageImpl;
import com.buffermanager.RowFactory;

public class ScanOperator implements Operator {
    private final BufferManager bufferManager;
    private final String filePath;

    private int currentPageNum;
    private int currRowNum;
    private Page currentPage;
    private int rowCountInPage;

    private boolean isOpen;


    public ScanOperator(BufferManager bufferManager, String filePath) {
        this.bufferManager = bufferManager;
        this.filePath = filePath;
        this.isOpen = false;
    }

    @Override
    public void open() {
        this.currentPageNum = 0;
        this.currRowNum = 0;
        this.currentPage = bufferManager.getPage(currentPageNum, filePath);

        if (currentPage == null) {
            throw new RuntimeException("Failed to open file: " + filePath);
        }

        this.rowCountInPage = ((PageImpl) currentPage).getRowCount();
        this.isOpen = true;
    }

    @Override
    public CommonRow next() {
        if (!isOpen) {
            throw new IllegalStateException("Operator not open");
        }

   
        while (true) {
            if (currRowNum < rowCountInPage) {
                if (currentPage == null){return null;}
                RowFactory rf = RowFactory.getRfFromFileName(filePath);
                CommonRow record =  currentPage.getRow(currRowNum, rf);
                currRowNum++;
                if (record != null) {
                    return record;
                }
            } else {
                // Move to next page
                bufferManager.unpinPage(currentPageNum, filePath);
                currentPageNum++;
                currRowNum = 0;
                try {
                    currentPage = bufferManager.getPage(currentPageNum, filePath);
                } catch (Exception e) {
                    // System.out.println("error from buffer manager page not found...."+e);
                    currentPage = null;
                }

                if (currentPage == null) {
                    // No more pages
                    return null;
                }
                rowCountInPage = ((PageImpl) currentPage).getRowCount();
            }
        }
    }

    @Override
    public void close() {
        if (currentPage != null) {
            bufferManager.unpinPage(currentPageNum, filePath);
            currentPage = null;
        }
        this.isOpen = false;
    }
}
