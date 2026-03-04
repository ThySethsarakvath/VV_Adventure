package ai;

import java.util.ArrayList;
import java.util.PriorityQueue;
import java.util.Comparator;

import entity.Entity;
import main.GamePanel;

public class PathFinder {
    GamePanel gp;
    Node[][] node;
    public ArrayList<Node> pathList = new ArrayList<>();
    Node startNode;
    public Node goalNode;
    Node currentNode;
    boolean goalReached = false;
    int step = 0;

    // Priority queue only — no redundant ArrayList
    private PriorityQueue<Node> openQueue;

    // Cached comparator — avoid creating new object each call
    private static final Comparator<Node> NODE_COMPARATOR = (n1, n2) -> Integer.compare(n1.fCost, n2.fCost);

    // Track which nodes were touched so resetNodes() only clears those (not full
    // grid)
    private ArrayList<Node> touchedNodes = new ArrayList<>(256);

    public PathFinder(GamePanel gp) {
        this.gp = gp;
        instantiateNodes();
        openQueue = new PriorityQueue<>(64, NODE_COMPARATOR);
    }

    public void instantiateNodes() {
        node = new Node[gp.maxWorldCol][gp.maxWorldRow];

        for (int col = 0; col < gp.maxWorldCol; col++) {
            for (int row = 0; row < gp.maxWorldRow; row++) {
                node[col][row] = new Node(col, row);
            }
        }
    }

    public void resetNodes() {
        openQueue.clear();
        pathList.clear();

        // Only reset nodes that were actually used in the last search
        for (int i = 0; i < touchedNodes.size(); i++) {
            Node n = touchedNodes.get(i);
            n.open = false;
            n.checked = false;
            n.solid = false;
            n.parent = null;
            n.gCost = 0;
            n.hCost = 0;
            n.fCost = 0;
        }
        touchedNodes.clear();

        goalReached = false;
        step = 0;
    }

    public void setNodes(int startCol, int startRow, int goalCol, int goalRow, Entity entity) {
        // Check if coordinates are valid
        if (startCol < 0 || startCol >= gp.maxWorldCol || startRow < 0 || startRow >= gp.maxWorldRow ||
                goalCol < 0 || goalCol >= gp.maxWorldCol || goalRow < 0 || goalRow >= gp.maxWorldRow) {
            return;
        }
        resetNodes();

        startNode = node[startCol][startRow];
        currentNode = startNode;
        goalNode = node[goalCol][goalRow];

        // OPTIMIZATION: Only set solid flags in a bounded region around start->goal
        // instead of scanning the ENTIRE map every call.
        int minCol = Math.max(0, Math.min(startCol, goalCol) - 15);
        int maxCol = Math.min(gp.maxWorldCol - 1, Math.max(startCol, goalCol) + 15);
        int minRow = Math.max(0, Math.min(startRow, goalRow) - 15);
        int maxRow = Math.min(gp.maxWorldRow - 1, Math.max(startRow, goalRow) + 15);

        for (int col = minCol; col <= maxCol; col++) {
            for (int row = minRow; row <= maxRow; row++) {
                Node n = node[col][row];

                // Check tile collision
                int tileNum = gp.tileM.mapTileNum[gp.currentMap][col][row];
                n.solid = gp.tileM.tile[tileNum].collision;

                // Check interactive tiles only if not already solid
                // OPTIMIZATION: Only check nearby interactive tiles, not all 300
                if (!n.solid) {
                    for (int i = 0; i < gp.iTile[1].length; i++) {
                        if (gp.iTile[gp.currentMap][i] != null &&
                                gp.iTile[gp.currentMap][i].destructible == true) {
                            int iTileCol = gp.iTile[gp.currentMap][i].worldX / gp.tileSize;
                            int iTileRow = gp.iTile[gp.currentMap][i].worldY / gp.tileSize;
                            if (iTileCol == col && iTileRow == row) {
                                n.solid = true;
                                break;
                            }
                        }
                    }
                }

                touchedNodes.add(n);
            }
        }

        // Initialize start node costs
        startNode.gCost = 0;
        startNode.hCost = Math.abs(startNode.col - goalNode.col) + Math.abs(startNode.row - goalNode.row);
        startNode.fCost = startNode.gCost + startNode.hCost;

        openQueue.add(startNode);
        startNode.open = true;
    }

    public boolean search() {
        int maxSteps = 200;

        while (!goalReached && step < maxSteps && !openQueue.isEmpty()) {
            currentNode = openQueue.poll();

            if (currentNode == goalNode) {
                goalReached = true;
                trackThePath();
                return true;
            }

            currentNode.checked = true;
            // No openList.remove() needed — only openQueue is used

            // Check adjacent nodes
            checkNode(currentNode.col, currentNode.row - 1); // Up
            checkNode(currentNode.col, currentNode.row + 1); // Down
            checkNode(currentNode.col - 1, currentNode.row); // Left
            checkNode(currentNode.col + 1, currentNode.row); // Right

            step++;
        }

        return goalReached;
    }

    private void checkNode(int col, int row) {
        if (col < 0 || col >= gp.maxWorldCol || row < 0 || row >= gp.maxWorldRow) {
            return;
        }

        Node n = node[col][row];

        if (!n.checked && !n.solid) {
            int newGCost = currentNode.gCost + 1;

            if (!n.open) {
                // First time visiting this node
                n.open = true;
                n.parent = currentNode;
                n.gCost = newGCost;
                n.hCost = Math.abs(n.col - goalNode.col) + Math.abs(n.row - goalNode.row);
                n.fCost = n.gCost + n.hCost;
                openQueue.add(n);
                touchedNodes.add(n);
            } else if (newGCost < n.gCost) {
                // Found a shorter path to this node — update it
                openQueue.remove(n);
                n.parent = currentNode;
                n.gCost = newGCost;
                n.fCost = n.gCost + n.hCost;
                openQueue.add(n);
            }
        }
    }

    public void trackThePath() {
        // Build path in reverse then flip — avoids O(n^2) from add(0,...)
        Node current = goalNode;
        int count = 0;
        while (current != startNode && current != null && count < 500) {
            pathList.add(current);
            current = current.parent;
            count++;
        }
        // Reverse the list
        int left = 0, right = pathList.size() - 1;
        while (left < right) {
            Node temp = pathList.get(left);
            pathList.set(left, pathList.get(right));
            pathList.set(right, temp);
            left++;
            right--;
        }
    }

    public void clearPath() {
        if (pathList != null)
            pathList.clear();
        if (openQueue != null)
            openQueue.clear();
        goalReached = false;
    }
}