package com.BTree;

import java.util.ArrayList;
import java.util.List;

class LeafNode extends Node {
    private List<Object> keys;  // The list of keys
    private List<Object> rids;  // The list of record ids (RIDs)
    private int nextPageId;     // PageId of the next leaf node
    private int prevPageId;     // PageId of the previous leaf node
    
    public LeafNode(int pageId, int maxKeys) {
        super(pageId, maxKeys);
        this.keys = new ArrayList<>(maxKeys);
        this.rids = new ArrayList<>(maxKeys);
        this.isLeaf = true;
        this.nextPageId = -1; // -1 indicates no next node
        this.prevPageId = -1; // -1 indicates no previous node
    }
    
    @Override
    public boolean isLeaf() {
        return true;
    }
    
    @Override
    public void insertKey(Object key, Object rid) {
        // Find the correct position to insert the key
        int pos = 0;
        while (pos < numKeys && ((Comparable) keys.get(pos)).compareTo(key) < 0) {
            pos++;
        }
        
        // Insert the key and RID at the correct position
        keys.add(pos, key);
        rids.add(pos, rid);
        numKeys++;
    }
    
    @Override
    public void splitNode() {
        // This is now handled in the BTreeImpl class
        // Left here for compatibility with the Node interface
    }
    
    public Object getKey(int index) {
        return keys.get(index);
    }
    
    public Object getRid(int index) {
        return rids.get(index);
    }
    
    public int getNextPageId() {
        return nextPageId;
    }
    
    public void setNextPageId(int nextPageId) {
        this.nextPageId = nextPageId;
    }
    
    public int getPrevPageId() {
        return prevPageId;
    }
    
    public void setPrevPageId(int prevPageId) {
        this.prevPageId = prevPageId;
    }
}
