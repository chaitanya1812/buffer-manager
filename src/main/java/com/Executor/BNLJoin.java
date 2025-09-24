package com.Executor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.buffermanager.BufferManager;
import com.buffermanager.CommonRow;
import com.buffermanager.Page;
import com.buffermanager.RowFactory;


    
public class BNLJoin implements Operator {
        private final Operator left, right;
        private final int leftJoinCol, rightJoinCol;
        private final BufferManager bufferManager;
        private final RowFactory lFactory, rFactory;
        private final String outerTempFile;
        private final int blockSize;
    
        private List<Page> leftBlock;
        private Map<ByteArrayWrapper, List<RowPointer>> hashTable;
        private Iterator<CommonRow> rightIterator;
        private CommonRow currentRightRow;
        private Iterator<CommonRow> leftMatches;
        private boolean leftEof;
    
        public BNLJoin(Operator left, Operator right, int leftJoinCol, int rightJoinCol,
                     BufferManager bufferManager, RowFactory lFactory, RowFactory rFactory,
                     String outerTempFile) {
            this.left = left;
            this.right = right;
            this.leftJoinCol = leftJoinCol;
            this.rightJoinCol = rightJoinCol;
            this.bufferManager = bufferManager;
            this.lFactory = lFactory;
            this.rFactory = rFactory;
            this.outerTempFile = outerTempFile;
            
            // Calculate block size: N = (B - C)/2
            int B = bufferManager.bufferSize;
            int C = 2; // 1 buffer frame for each input
            this.blockSize = Math.max((B - C)/2, 1);
            
            this.leftBlock = new ArrayList<>();
        }
    
        @Override
        public void open() {
            left.open();
            right.open();
            loadNextLeftBlock();
        }
    
        private boolean loadNextLeftBlock() {
            clearCurrentBlock();
            hashTable = new HashMap<>();
            int pagesLoaded = 0;
    
            while (pagesLoaded < blockSize) {
                CommonRow leftRow = left.next();
                if (leftRow == null) {
                    leftEof = true;
                    break;
                }
    
                Page currentPage;
                if (leftBlock.isEmpty() || leftBlock.get(leftBlock.size()-1).isFull(leftRow)) {
                    currentPage = bufferManager.createPage(outerTempFile);
                    // currentPage.setDirty(false); // Never mark dirty
                    leftBlock.add(currentPage);
                    pagesLoaded++;
                } else {
                    currentPage = leftBlock.get(leftBlock.size()-1);
                }
    
                int rowId = currentPage.insertRow(leftRow);
                byte[] key = leftRow.getColumnBytesByIndex(leftJoinCol);
                // System.out.print("left_col'"+(new String(key))+"'");
                hashTable.computeIfAbsent(new ByteArrayWrapper(key), 
                    k -> new ArrayList<>()).add(new RowPointer(currentPage.getPid(), rowId));
            }
            //if (pagesLoaded > 0) {System.err.println("loaded left block with pages : "+pagesLoaded);}
    
            if (!hashTable.isEmpty()) {
                resetRightIterator();
                return true;
            }
            return false;
        }
    
        private void resetRightIterator() {
            rightIterator = new RightIterator();
        }
    
        @Override
        public CommonRow next() {
            while (true) {
                if (leftMatches != null && leftMatches.hasNext()) {
                    CommonRow leftRow = leftMatches.next();
                    CommonRow combinedRow =  leftRow.concat(currentRightRow);
                    // System.out.print("cols "+combinedRow.getNumColumns()+": ");
                    // for (byte[] col : combinedRow.getColumns()) {
                    //     System.out.print("'"+(new String(col))+"'\t");
                    // }
                    // System.out.println();
                    return combinedRow;
                }
    
                if (rightIterator == null || !rightIterator.hasNext()) {
                    if (!loadNextLeftBlock()) return null;
                    continue;
                }
    
                currentRightRow = rightIterator.next();
                byte[] rightKey = currentRightRow.getColumnBytesByIndex(rightJoinCol);
                // System.out.print("right_col'"+(new String(rightKey))+"'");
                List<RowPointer> pointers = hashTable.get(new ByteArrayWrapper(rightKey));
    
                if (pointers != null) {
                    leftMatches = pointers.stream()
                        .map(ptr -> {
                            Page page = bufferManager.getPage(ptr.pageId, outerTempFile);
                            CommonRow row = page.getRow(ptr.rowId, lFactory);
                            bufferManager.unpinPage(ptr.pageId, outerTempFile);
                            return row;
                        })
                        .iterator();
                }
            }
        }
    
        private void clearCurrentBlock() {
            for (Page page : leftBlock) {
                bufferManager.unpinPage(page.getPid(), outerTempFile);
            }
            if (leftBlock != null) { leftBlock.clear(); }
            if (hashTable != null) { hashTable.clear(); }
            leftMatches = null;
            currentRightRow = null;
        }
    
        @Override
        public void close() {
            clearCurrentBlock();
            left.close();
            right.close();
        }
    
        // private class RightIterator implements Iterator<CommonRow> {
        //     @Override
        //     public boolean hasNext() {
        //         // return right.hasNext();
        //         return next() != null;
        //     }
    
        //     @Override
        //     public CommonRow next() {
        //         return right.next();
        //     }
        // }

        private class RightIterator implements Iterator<CommonRow> {
            private CommonRow nextRow;
            
            public RightIterator() {
                nextRow = right.next();
            }
            
            @Override
            public boolean hasNext() {
                return nextRow != null;
            }
            
            @Override
            public CommonRow next() {
                CommonRow current = nextRow;
                nextRow = right.next();
                return current;
            }
        }
    
        private static class RowPointer {
            final int pageId, rowId;
            RowPointer(int pageId, int rowId) {
                this.pageId = pageId;
                this.rowId = rowId;
            }
        }
    
        private static class ByteArrayWrapper {
            private final byte[] data;
            public ByteArrayWrapper(byte[] data) { this.data = data; }
            // @Override public boolean equals(Object o) { /* byte array equality */ }
            // @Override public int hashCode() { /* byte array hash */ }
            @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ByteArrayWrapper)) return false;
            return Arrays.equals(data, ((ByteArrayWrapper) o).data);
        }
        
        @Override
        public int hashCode() {
            return Arrays.hashCode(data);
        }
        }
    }