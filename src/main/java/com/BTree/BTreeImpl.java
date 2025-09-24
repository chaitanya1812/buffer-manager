package com.BTree;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

import com.buffermanager.BufferManager;
import com.buffermanager.Page;
import com.catalog.*;

   

public class BTreeImpl<K extends Comparable<K>> implements BTree<K, Rid> {

    
    private int rootPageId;      // Page ID of the root node
    private int height;          // Height of the tree
    private String indexFileName; // Name of the index file
    private String IndexfilePath;      // File path of the index file
    private BufferManager bufferManager; // Reference to the buffer manager
    // private int maxKeys;         // Maximum number of keys in a node
    private int maxLeafKeys;     // Maximum number of keys in a leaf node
    private int maxNonLeafKeys;  // Maximum number of keys in a non-leaf node
    public int keyLength;
    public String ColumnName;
    public Page metadataPage;

    private static final int PAGE_SIZE = 4096;  // Page size (4KB)
    private static final int RID_SIZE = 8;  // Size of the RID (pid, rid)
    private static final int POINTER_SIZE = 4;  // Size of a page pointer
    private static final int LEAF_HEADER_SIZE = 13;  // Size of the leaf node header
    private static final int LEAF_POINTER_SIZE = 8;  // Size of the next/prev pointers

    // takes index file name, column name and buffer manager
    public BTreeImpl(String indexFileName, String ColumnName , BufferManager bufferManager) {
        this.indexFileName = indexFileName;
        this.ColumnName = ColumnName;
        this.bufferManager = bufferManager;
        String movieTableName = "movies";

        // get or create index file and update catalog
        File myFile = new File(indexFileName);
        if (indexFileName != "" && myFile.exists()){
            this.indexFileName = indexFileName;
                Catalog.Table movies = Catalog.getInstance().getTable(movieTableName);
                Catalog.Index newInd = new Catalog.Index(ColumnName, indexFileName);
                movies.addIndex(newInd);
         } else {
            Catalog cat = Catalog.getInstance();
            Catalog.Index indexInfo = cat.getIndex(movieTableName, ColumnName);
            if (indexInfo == null || indexInfo.indexFile == "" || checkFile(indexInfo.indexFile) == false) {
                // If the index is not found, create and register it
                LocalDateTime now = LocalDateTime.now();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss");
                String timestamp = now.format(formatter);
                String filePath = "output/indexfile_" + ColumnName + "_" + timestamp + ".idx";
                keyLength = ComputeKeyLength(ColumnName);
                // Get the Movies table
                Catalog.Table movies = cat.getTable(movieTableName);
                Catalog.Index newInd = new Catalog.Index(ColumnName, filePath);
                movies.addIndex(newInd);
                indexInfo = cat.getIndex(movieTableName, ColumnName);
                System.out.println("Index created and registered: " + filePath);
            }
            // get the updated index file name from the index info from catalog
            this.indexFileName = indexInfo.indexFile;
         }
         // update the index file name
         indexFileName =  this.indexFileName;


        maxLeafKeys = computeMaxKeys(true);
        maxNonLeafKeys = computeMaxKeys(false);

        System.out.println("Max leaf keys: " + maxLeafKeys);
        System.out.println("Max non-leaf keys: " + maxNonLeafKeys);
        System.out.println("Catalog entry:"+ Catalog.getInstance().getIndex("movies", ColumnName));


        boolean rootIdFound = false;
         try{
            this.rootPageId = getRootIDFromMetadata();
            rootIdFound = true;
         }catch (Exception e) {
            System.err.println("new file..no root found");
        }
        

        
        if (rootIdFound){
            height = readInt(metadataPage.getData(), 4);
            return;
        }

        // handle metadata page
        createMetadataPage();

        // Create a root leaf node
        Page rootPage = bufferManager.createPage(indexFileName);
        this.height = 1;

        this.rootPageId = rootPage.getPid();
        // update root page id in metadata
        updateRootPageInMetadata(rootPageId);
        
        // Initialize root as a leaf node
        LeafNode rootNode = new LeafNode(rootPageId, maxLeafKeys);
        writeNode(rootNode, rootPage);
    }

    private boolean checkFile(String fs) {
        File myfs = new File(fs);
        return myfs.exists();
    }
    
    private int ComputeKeyLength(String ColumnName)
    {
            switch (ColumnName) {
                case "movieId":
                    return 9;  // Example: movieId length is 9 bytes
                case "title":
                    return 30;  // Example: movieTitle length is 30 bytes
                default:
                    throw new IllegalArgumentException("Unsupported ColumnName: " + ColumnName);
            }
    }

    private int computeMaxKeys(boolean isLeaf) {
        if (isLeaf) {
             // Leaf node: (PAGE_SIZE - header - next/prev pointers) / (keylength+key + RID)
        int availableSpace = PAGE_SIZE - LEAF_HEADER_SIZE - LEAF_POINTER_SIZE;
        return availableSpace / (4+ keyLength + RID_SIZE);
         } 
         else {
        // Non-leaf node: (PAGE_SIZE - header) / (key + pointer)
        // Non-leaf header = 13 bytes (same as leaf) + 4 bytes (first child pointer)
        int nonLeafHeaderSize = LEAF_HEADER_SIZE + POINTER_SIZE;
        int availableSpace = PAGE_SIZE - nonLeafHeaderSize;
        return availableSpace / (4+ keyLength + POINTER_SIZE);
        } 
    }
    

    public int createMetadataPage(){
        metadataPage = bufferManager.createPage(indexFileName);
        return metadataPage.getPid();
    } 

    public void updateRootPageInMetadata(int rootPid){
        byte[] data = new byte[8];

        // first 4 bytes for the root page ID
        writeInt(data, 0, rootPid);

        // first 4 bytes for the root page ID
        writeInt(data, 4, height);

        metadataPage.setData(data);

        bufferManager.markDirty(0, indexFileName);
    }

    public int getRootIDFromMetadata(){
        Page mdPage = bufferManager.getPage(0, indexFileName);
        metadataPage = mdPage;
        bufferManager.unpinPage(0, indexFileName);
        return readInt(mdPage.getData(), 0);
    }

    @Override
    public void pinFirstNLevels(int n){
        int rid = getRootIDFromMetadata();
        iterAndGetPage(rid, 1, n);
        
    }

    private void iterAndGetPage(int pid, int level, int targetLevel) {
        if (level > targetLevel){
            return;
        }
        Node node = readNode(pid);
        
        // pin the page
        bufferManager.getPage(pid, indexFileName); 

        if (node.isLeaf()) {
            return;
        }
        if (level == targetLevel){
            return;
        }
        NonLeafNode nonLeafNode = (NonLeafNode) node;
        List<Integer> cids = nonLeafNode.childrenPageIds;
        for (Integer cid : cids) {
            iterAndGetPage(cid, level+1, targetLevel);
        }
    }
    
    
    // Writes a node to a page and marks it as dirty
    private void writeNode(Node node, Page page) {
        // Serialize the node
        byte[] serializedNode = serializeNode(node);
        
        // Update the page data
        page.setData(serializedNode);
        
        // Mark the page as dirty
        bufferManager.markDirty(page.getPid(), indexFileName);
        
        // Unpin the page
        bufferManager.unpinPage(page.getPid(), indexFileName);
    }
    
    // Writes a node to disk using the buffer manager
    private void writeNode(Node node) {
        // Get the page from the buffer manager
        Page page = bufferManager.getPage(node.getPageId(), indexFileName);
        
        // Write the node to the page
        writeNode(node, page);
    }
    

    // Reads a node from disk using the buffer manager
    private Node readNode(int pageId) {
        // Get the page from the buffer manager
        Page page = bufferManager.getPage(pageId, indexFileName);
        
        // Get the data from the page
        byte[] serializedNode = page.getData();
        
        // Deserialize the node
        Node node = deserializeNode(serializedNode);
        
        // pin the page
        bufferManager.unpinPage(pageId, indexFileName);
        
        return node;
    }
    
    // Creates a new node of the specified type
    private Node createNode(boolean isLeaf) {
        // Create a new page
        Page page = bufferManager.createPage(indexFileName);
        int pageId = page.getPid();
        
        // Create the node
        Node node;
        if (isLeaf) {
            node = new LeafNode(pageId, maxLeafKeys);
        } else {
            node = new NonLeafNode(pageId, maxNonLeafKeys);
            // NonLeafNode nlNode = (NonLeafNode) node;
            // for (int i = 0; i < pointerPageIds.length; i++) {
            //     nlNode.childrenPageIds.add(pointerPageIds[i]);
            // }
        }
        
        // Write the node to the page
        writeNode(node, page);
        
        return node;
    }
    
    // Serializes a node into a byte array
    private byte[] serializeNode(Node node) {
        // This is a simplified version; in reality, you'd need to handle
        // serialization of different node types and their contents
        
        // Determine the size needed for the serialized node
        int size = calculateSerializedSize(node);
        byte[] data = new byte[size];
        
        // Reserve first byte for node type (0 for leaf, 1 for non-leaf)
        data[0] = (byte) (node.isLeaf() ? 0 : 1);
        
        // Reserve next 4 bytes for the page ID
        writeInt(data, 1, node.getPageId());
        
        // Reserve next 4 bytes for the number of keys
        writeInt(data, 5, node.getNumKeys());
        
        // Reserve next 4 bytes for max keys
        writeInt(data, 9, node.getMaxKeys());
        
        int offset = 13; // Starting offset after header
        
        if (node.isLeaf()) {
            LeafNode leafNode = (LeafNode) node;
            
            // Write next and prev pointers
            writeInt(data, offset, leafNode.getNextPageId());
            offset += 4;
            writeInt(data, offset, leafNode.getPrevPageId());
            offset += 4;
            
            // Write keys and RIDs
            for (int i = 0; i < leafNode.getNumKeys(); i++) {
                K key = (K) leafNode.getKey(i);
                Rid rid = (Rid) leafNode.getRid(i);
                
                // Serialize key (assuming it's a string or has a toString method)
                byte[] keyBytes = key.toString().getBytes();
                writeInt(data, offset, keyBytes.length);
                offset += 4;
                System.arraycopy(keyBytes, 0, data, offset, keyBytes.length);
                offset += keyBytes.length;
                
                // Serialize RID (page ID and slot ID)
                writeInt(data, offset, rid.getPageId());
                offset += 4;
                writeInt(data, offset, rid.getSlotId());
                offset += 4;
            }
        } else {
            NonLeafNode nonLeafNode = (NonLeafNode) node;
            
            // Write child pointers and keys
            // First child pointer
            if (nonLeafNode.childrenPageIds.size() > 0) 
            {
                writeInt(data, offset, nonLeafNode.getChildPageId(0));
                offset += 4;
            } 
            
            
            // Write keys and remaining child pointers
            for (int i = 0; i < nonLeafNode.getNumKeys(); i++) {
                K key = (K) nonLeafNode.getKey(i);
                
                // Serialize key
                byte[] keyBytes = key.toString().getBytes();
                writeInt(data, offset, keyBytes.length);
                offset += 4;
                System.arraycopy(keyBytes, 0, data, offset, keyBytes.length);
                offset += keyBytes.length;
                
                // Write next child pointer
                writeInt(data, offset, nonLeafNode.getChildPageId(i + 1));
                offset += 4;
            }
        }
        
        return data;
    }
    
    // Calculates the size needed for serializing a node
    private int calculateSerializedSize(Node node) {
        // Base size for header information
        int size = 13; // 1 byte for node type + 4 bytes for pageId + 4 bytes for numKeys + 4 bytes for maxKeys
        
        if (node.isLeaf()) {
            LeafNode leafNode = (LeafNode) node;
            size += 8; // 4 bytes each for next and prev pointers
            
            // Size for keys and RIDs
            for (int i = 0; i < leafNode.getNumKeys(); i++) {
                K key = (K) leafNode.getKey(i);
                // 4 bytes for key length + key bytes + 8 bytes for RID (4 for pageId, 4 for slotId)
                size += 4 + key.toString().getBytes().length + 8;
            }
        } else {
            NonLeafNode nonLeafNode = (NonLeafNode) node;
            size += 4; // 4 bytes for first child pointer
            
            // Size for keys and remaining child pointers
            for (int i = 0; i < nonLeafNode.getNumKeys(); i++) {
                K key = (K) nonLeafNode.getKey(i);
                // 4 bytes for key length + key bytes + 4 bytes for child pointer
                size += 4 + key.toString().getBytes().length + 4;
            }
        }
        
        return size;
    }
    

    // Writes an integer to a byte array at a specific offset
    private void writeInt(byte[] data, int offset, int value) {
        data[offset] = (byte) (value >>> 24);
        data[offset + 1] = (byte) (value >>> 16);
        data[offset + 2] = (byte) (value >>> 8);
        data[offset + 3] = (byte) value;
    }
    
    // Reads an integer from a byte array at a specific offset
    private int readInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24) | 
               ((data[offset + 1] & 0xFF) << 16) | 
               ((data[offset + 2] & 0xFF) << 8) | 
               (data[offset + 3] & 0xFF);
    }
    
    // Deserializes a node from a byte array
    private Node deserializeNode(byte[] data) {
        boolean isLeaf = data[0] == 0;
        int pageId = readInt(data, 1);
        int numKeys = readInt(data, 5);
        int maxKeys = readInt(data, 9);
        
        int offset = 13; // Starting offset after header
        
        if (isLeaf) {
            LeafNode leafNode = new LeafNode(pageId, maxLeafKeys);
            
            // Read next and prev pointers
            int nextPageId = readInt(data, offset);
            offset += 4;
            int prevPageId = readInt(data, offset);
            offset += 4;
            
            leafNode.setNextPageId(nextPageId);
            leafNode.setPrevPageId(prevPageId);
            
            // Read keys and RIDs
            for (int i = 0; i < numKeys; i++) {
                // Read key
                int keyLength = readInt(data, offset);
                offset += 4;
                byte[] keyBytes = new byte[keyLength];
                System.arraycopy(data, offset, keyBytes, 0, keyLength);
                offset += keyLength;
                
                // Convert key bytes to appropriate type
                K key = convertBytesToKey(keyBytes);
                
                // Read RID
                int ridPageId = readInt(data, offset);
                offset += 4;
                int ridSlotId = readInt(data, offset);
                offset += 4;
                
                Rid rid = new Rid(ridPageId, ridSlotId);
                
                // Add key and RID to leaf node
                leafNode.insertKey(key, rid);
            }
            
            return leafNode;
        } else {
            NonLeafNode nonLeafNode = new NonLeafNode(pageId, maxNonLeafKeys);
            
            // Read first child pointer
            int firstChildPageId = readInt(data, offset);
            offset += 4;
            nonLeafNode.insertChild(0, firstChildPageId);
            
            // Read keys and remaining child pointers
            for (int i = 0; i < numKeys; i++) {
                // Read key
                int keyLength = readInt(data, offset);
                offset += 4;
                byte[] keyBytes = new byte[keyLength];
                System.arraycopy(data, offset, keyBytes, 0, keyLength);
                offset += keyLength;
                
                // Convert key bytes to appropriate type
                K key = convertBytesToKey(keyBytes);
                
                // Read next child pointer
                int childPageId = readInt(data, offset);
                offset += 4;
                
                // Add key and child pointer to non-leaf node
                nonLeafNode.insertKey(key);
                nonLeafNode.insertChild(i + 1, childPageId);
            }
            
            return nonLeafNode;
        }
    }
    
    // Converts bytes to a key 
    private K convertBytesToKey(byte[] keyBytes) {
        String keyStr = new String(keyBytes);
        return (K) keyStr;
    }
    
    @Override
    public void insert(K key, Rid rid) {
        // Start insertion at the root
        Node rootNode = readNode(rootPageId);
        NodeAndKey<K> result = insertRecursive(rootNode, key, rid);
        
        // If the root was split, create a new root
        if (result != null) {
            //  int[] nodechild = {node.getPageId()};
            // Create a new root
            Node newRoot = createNode(false);
            NonLeafNode nonLeafRoot = (NonLeafNode) newRoot;
            
            // Add the original root as the first child
            nonLeafRoot.insertChild(0, rootPageId);
            
            // Add the new key and split node as the second child
            nonLeafRoot.insertKey(result.key);
            nonLeafRoot.insertChild(1, result.rightNodePageId);
            
            // Update the root page ID and height
            rootPageId = nonLeafRoot.getPageId();
            height++;

            // update root page id in metadata
            updateRootPageInMetadata(rootPageId);

            //System.out.println("non-leaf root keys: " + nonLeafRoot.getNumKeys());
            // Write the new root to disk
            writeNode(nonLeafRoot);
        }
    }
    
     // @param node The current node
     // @param key The key to insert
     // @param rid The record ID to insert
     // @return NodeAndKey object if the node was split, null otherwise

    private NodeAndKey<K> insertRecursive(Node node, K key, Rid rid) {
        if (node.isLeaf()) {
            LeafNode leafNode = (LeafNode) node;
            
            // Insert the key and RID
            leafNode.insertKey(key, rid);
            
          //  System.out.println("Leaf node keys: " + leafNode.getNumKeys());
            // Write the updated node to disk
            writeNode(leafNode);
            
            // If the node is full, split it
            if (leafNode.isFull()) {
                return splitLeafNode(leafNode);
            }
            
            return null;
        } else {
            NonLeafNode nonLeafNode = (NonLeafNode) node;
            
            // Find the child to recurse into
            int childIndex = findChildIndex(nonLeafNode, key);
            int childPageId = nonLeafNode.getChildPageId(childIndex);
            
            // Read the child node from disk
            Node childNode = readNode(childPageId);
            
            // Recursively insert into the child node
            NodeAndKey<K> result = insertRecursive(childNode, key, rid);
            
            // If the child was split, insert the promoted key into this node
            if (result != null) {
                nonLeafNode.insertKey(result.key);
                nonLeafNode.insertChild(childIndex + 1, result.rightNodePageId);

             //  System.out.println("Non-leaf node keys: " + nonLeafNode.getNumKeys());
                
                // Write the updated node to disk
                writeNode(nonLeafNode);
                
                // If this node is now full, split it
                if (nonLeafNode.isFull()) {
                    return splitNonLeafNode(nonLeafNode);
                }
            }
            
            return null;
        }
    }
    

    // Finds the child index for a key in a non-leaf node
    // @param node The non-leaf node
    // @param key The key to find the child index for
    // @return The child index

    private int findChildIndex(NonLeafNode node, K key) {
        int i = 0;
        while (i < node.getNumKeys() && key.compareTo((K) node.getKey(i)) >= 0) {
            i++;
        }
        return i;
    }
    
     // Splits a leaf node
     // @param node The leaf node to split
     // @return A NodeAndKey containing the promoted key and the new right node's page ID
    private NodeAndKey<K> splitLeafNode(LeafNode node) {
        int midIndex = (node.getMaxKeys() + 1) / 2;
        
        // Create a new right node
        Node rightNodeObj = createNode(true);
        LeafNode rightNode = (LeafNode) rightNodeObj;
        
        // Move half of the keys and RIDs to the right node
        for (int i = midIndex; i < node.getNumKeys(); i++) {
            rightNode.insertKey(node.getKey(i), node.getRid(i));
        }
        
        // Update the left node's number of keys
        node.setNumKeys(midIndex);
        
        // Update the linked list pointers
        rightNode.setNextPageId(node.getNextPageId());
        rightNode.setPrevPageId(node.getPageId());
        
        if (node.getNextPageId() != -1) {
            LeafNode nextNode = (LeafNode) readNode(node.getNextPageId());
            nextNode.setPrevPageId(rightNode.getPageId());
            writeNode(nextNode);
        }
        
        node.setNextPageId(rightNode.getPageId());
        
        // Write both nodes to disk
        writeNode(node);
        writeNode(rightNode);
        
        // Return the promoted key and right node's page ID
        return new NodeAndKey<>((K) rightNode.getKey(0), rightNode.getPageId());
    }
    
    
     // Splits a non-leaf node
     // @param node The non-leaf node to split
     // @return A NodeAndKey containing the promoted key and the new right node's page ID
    private NodeAndKey<K> splitNonLeafNode(NonLeafNode node) {
        int midIndex = node.getMaxKeys() / 2;
        
        int[] nodechild = {node.getPageId()};
        // Create a new right node
        Node rightNodeObj = createNode(false);
        NonLeafNode rightNode = (NonLeafNode) rightNodeObj;
        
        // Save the middle key to be promoted
        K middleKey = (K) node.getKey(midIndex);
        
        // Move the keys and children to the right node
        // First, move the (midIndex+1)th child
        rightNode.insertChild(0, node.getChildPageId(midIndex + 1));
        
        // Then move the remaining keys and children
        for (int i = midIndex + 1; i < node.getNumKeys(); i++) {
            rightNode.insertKey(node.getKey(i));
            rightNode.insertChild(i - midIndex, node.getChildPageId(i + 1));
        }
        // remove the left childern keys in node
        // Update the left node's number of keys
        node.setNumKeys(midIndex);
        
        // Write both nodes to disk
        writeNode(node);
        writeNode(rightNode);
        
        // Return the promoted key and right node's page ID
        return new NodeAndKey<>(middleKey, rightNode.getPageId());
    }
    
    @Override
    public Iterator<Rid> search(K key) {
        // Start search from the root and find the leaf node containing the key
        LeafNode leafNode = findLeafNode(readNode(rootPageId), key);
        
        // Search for the key in the leaf node
        // List<Rid> result = new ArrayList<>();
        // for (int i = 0; i < leafNode.getNumKeys(); i++) {
        //     if (key.compareTo((K) leafNode.getKey(i)) == 0) {
        //         result.add((Rid) leafNode.getRid(i));
        //     }
        // }
        
        // return result.iterator();
        return new RangeIterator(leafNode, key, key);
    }
    

    // Finds the leaf node that may contain the key
    // @param node The current node
    // @param key The key to search for
    // @return The leaf node that may contain the key

    private LeafNode findLeafNode(Node node, K key) {
        if (node.isLeaf()) {
            return (LeafNode) node;
        } else {
            NonLeafNode nonLeafNode = (NonLeafNode) node;
            int childIndex = findChildIndex(nonLeafNode, key);
            int childPageId = nonLeafNode.getChildPageId(childIndex);
            Node childNode = readNode(childPageId);
            return findLeafNode(childNode, key);
        }
    }
    
    @Override
    public Iterator<Rid> rangeSearch(K startKey, K endKey) {
        // Find the leaf node containing the start key
        LeafNode leafNode = findLeafNode(readNode(rootPageId), startKey);
        
        // Return an iterator that will traverse the leaf nodes
        return new RangeIterator(leafNode, startKey, endKey);
    }
    
    // Method to ensure all changes are persisted to disk
    public void flushChanges() {
        bufferManager.force();
    }
    
    
     // Iterator for range queries

    private class RangeIterator implements Iterator<Rid> {
        private LeafNode currentNode;
        private int currentIndex;
        private final K endKey;
        private List<Rid> buffer;
        private int bufferIndex;
        
        public RangeIterator(LeafNode startNode, K startKey, K endKey) {
            this.currentNode = startNode;
            this.endKey = endKey;
            this.buffer = new ArrayList<>();
            this.bufferIndex = 0;
            
            // Find the starting index in the first leaf node
            for (currentIndex = 0; currentIndex < currentNode.getNumKeys(); currentIndex++) {
                if (startKey.compareTo((K) currentNode.getKey(currentIndex)) <= 0) {
                    break;
                }
            }
            
            // Fill the buffer with the first batch of results
            fillBuffer();
        }
        
        private void fillBuffer() {
            buffer.clear();
            bufferIndex = 0;
            
            while (currentNode != null && buffer.isEmpty()) {
                for (; currentIndex < currentNode.getNumKeys(); currentIndex++) {
                    K key = (K) currentNode.getKey(currentIndex);

                    // Stop if key > endKey
                    if (key.compareTo(endKey) > 0) {
                        currentNode = null; // Stop iteration
                        return;
                    }

                    // Add the RID to the buffer
                    buffer.add((Rid) currentNode.getRid(currentIndex));
                }

                // Move to next leaf node if needed
                if (currentNode != null && currentIndex >= currentNode.getNumKeys()) {
                    if (currentNode.getNextPageId() != -1) {
                        currentNode = (LeafNode) readNode(currentNode.getNextPageId());
                        currentIndex = 0;
                    } else {
                        currentNode = null; // No more nodes
                    }
                }
            }
    }

    @Override
    public boolean hasNext() {
        if (bufferIndex < buffer.size()) {
            return true;
        }

        // If buffer is empty, try to fill it again
        fillBuffer();
        return bufferIndex < buffer.size(); // Return true if new elements were added
    }

    @Override
    public Rid next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }

        return buffer.get(bufferIndex++);
    }
}
    
    
     // Helper class to return a node and a key after a split
    private static class NodeAndKey<K> {
        K key;
        int rightNodePageId;
        
        public NodeAndKey(K key, int rightNodePageId) {
            this.key = key;
            this.rightNodePageId = rightNodePageId;
        }
    }
}

