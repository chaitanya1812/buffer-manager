package com.BTree;

public abstract class Node {

        protected int pageId;        // Page ID of the node
        protected int numKeys;       // The number of keys in the node
        protected int maxKeys;       // The maximum number of keys allowed in the node
        protected boolean isLeaf;    // Whether the node is a leaf node or not
        
        // Constructor for the Node class
        public Node(int pageId, int maxKeys) {
            this.pageId = pageId;
            this.maxKeys = maxKeys;
            this.numKeys = 0;
            this.isLeaf = false; // Default to false (will be overridden in LeafNode and NonLeafNode)
        }
    
        // Getter for pageId
        public int getPageId() {
            return pageId;
        }
    
        // Getter for the number of keys in the node
        public int getNumKeys() {
            return numKeys;
        }
    
        // Getter for max number of keys allowed in the node
        public int getMaxKeys() {
            return maxKeys;
        }
    
        // Setter for numKeys (used when inserting keys)
        public void setNumKeys(int numKeys) {
            this.numKeys = numKeys;
        }
    
        // Check if the node is a leaf node
        public abstract boolean isLeaf();
    
        // Abstract method for inserting a key in the node, needs to be implemented by subclasses
        public abstract void insertKey(Object key, Object rid);
    
        // Abstract method for splitting the node, needs to be implemented by subclasses
        public abstract void splitNode();
    
        // Method to check if the node is full (i.e., has reached its max number of keys)
        public boolean isFull() {
            return numKeys == maxKeys;
        }
    
    }
    
