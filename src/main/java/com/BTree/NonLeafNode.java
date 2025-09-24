package com.BTree;

import java.util.ArrayList;
import java.util.List;

class NonLeafNode extends Node {
    public List<Object> keys;            // List of keys in the node
    public List<Integer> childrenPageIds; // List of child page IDs
    
    public NonLeafNode(int pageId, int maxKeys) {
        super(pageId, maxKeys);
        this.keys = new ArrayList<>(maxKeys);
        this.childrenPageIds = new ArrayList<>(maxKeys + 1);
        this.isLeaf = false;
    }
    
    @Override
    public boolean isLeaf() {
        return false;
    }
    
    @Override
    public void insertKey(Object key, Object rid) {
        insertKey(key);
    }
    
    public void insertKey(Object key) {
        // Find the correct position to insert the key
        int pos = 0;
        while (pos < numKeys && ((Comparable) keys.get(pos)).compareTo(key) < 0) {
            pos++;
        }
        
        // Insert the key at the correct position
        keys.add(pos, key);
        numKeys++;
    }
    
    @Override
    public void splitNode() {
        // This is now handled in the BTreeImpl class
        // Left here for compatibility with the Node interface
    }
    
    public void insertChild(int index, int childPageId) {
        if (index <= childrenPageIds.size()) {
            childrenPageIds.add(index, childPageId);
        } else {
            // Ensure the list has enough elements
            while (childrenPageIds.size() < index) {
                childrenPageIds.add(-1); // Add placeholder values
            }
            childrenPageIds.add(childPageId);
        }
    }
    
    public int getChildPageId(int index) {
        return childrenPageIds.get(index);
    }
    
    public Object getKey(int index) {
        return keys.get(index);
    }
}