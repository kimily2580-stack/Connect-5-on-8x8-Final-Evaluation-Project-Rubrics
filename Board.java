package ICS4U1.Connect5;

import java.util.*;

public class Board {
    public static final int BOARD_SIZE = 8;
    public static final int EMPTY = 0;
    public static final int BLACK = 1;   // Black stone (AI)
    public static final int WHITE = -1;  // White stone (human)
    public static final int TOTAL_DROPS = 14;   // total number of stones to place in drop phase (both players combined)
    public static final int MAX_MOVES_NO_WIN = 60;  // max moves (both players) before declaring a draw
    public static final double DEFENSE_WEIGHT = 1.5;  // weight to penalize opponent's score in evaluation

    private int[][] grid;

    // Directions for adjacent neighbor checking (8 surrounding directions)
    private static final int[][] ADJACENT_DIRECTIONS = {
            {-1, -1}, {-1, 0}, {-1, 1},
            {0, -1},           {0, 1},
            {1, -1},  {1, 0},  {1, 1}
    };

    // Directions for win checking (representing lines to check in one direction; opposite direction will also be checked)
    private static final int[][] WIN_DIRECTIONS = {
            {1, 0},   // vertical (downwards, and upwards in opposite check)
            {0, 1},   // horizontal (rightwards, and leftwards in opposite check)
            {1, 1},   // diagonal down-right (and up-left)
            {1, -1}   // diagonal down-left (and up-right)
    };

    // Move action types (either drop a new stone or move an existing stone)
    public static enum ActionType { DROP, MOVE }

    // Inner class representing a move (either a drop or a move action)
    public static class Move {
        public ActionType type;
        public int r1, c1;
        public int r2, c2;
        public Move(ActionType type, int r1, int c1, int r2, int c2) {
            this.type = type;
            this.r1 = r1;
            this.c1 = c1;
            this.r2 = r2;
            this.c2 = c2;
        }
        // Factory method for a drop move
        public static Move drop(int r, int c) {
            return new Move(ActionType.DROP, r, c, -1, -1);
        }
        // Factory method for a move (relocate) action
        public static Move move(int r1, int c1, int r2, int c2) {
            return new Move(ActionType.MOVE, r1, c1, r2, c2);
        }
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            Move other = (Move) obj;
            if (this.type != other.type) return false;
            if (this.type == ActionType.DROP) {
                // For drop moves, only the target position matters
                return this.r1 == other.r1 && this.c1 == other.c1;
            } else {
                // For move actions, both source and destination must match
                return this.r1 == other.r1 && this.c1 == other.c1 &&
                        this.r2 == other.r2 && this.c2 == other.c2;
            }
        }
        @Override
        public int hashCode() {
            // Compute hash based on move type and coordinates
            if (this.type == ActionType.DROP) {
                return Objects.hash(type, r1, c1);
            } else {
                return Objects.hash(type, r1, c1, r2, c2);
            }
        }
        @Override
        public String toString() {
            if (type == ActionType.DROP) {
                return "Drop at (" + r1 + "," + c1 + ")";
            } else {
                return "Move (" + r1 + "," + c1 + ") -> (" + r2 + "," + c2 + ")";
            }
        }
    }

    // Helper class for internal use: represents a board position (row, col), used in search area calculations
    private static class Position {
        int r, c;
        Position(int r, int c) { this.r = r; this.c = c; }
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Position pos = (Position) o;
            return r == pos.r && c == pos.c;
        }
        @Override
        public int hashCode() {
            return Objects.hash(r, c);
        }
    }

    // Constructor: initialize an empty board
    public Board() {
        grid = new int[BOARD_SIZE][BOARD_SIZE];
        // All cells default to 0 (EMPTY)
    }

    // Copy constructor: create a deep copy of an existing board
    public Board(Board other) {
        this();
        for (int i = 0; i < BOARD_SIZE; i++) {
            System.arraycopy(other.grid[i], 0, this.grid[i], 0, BOARD_SIZE);
        }
    }

    // Count the number of black and white pieces on the board
    public int[] countPieces() {
        int blackCount = 0;
        int whiteCount = 0;
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                if (grid[r][c] == BLACK) {
                    blackCount++;
                } else if (grid[r][c] == WHITE) {
                    whiteCount++;
                }
            }
        }
        return new int[]{ blackCount, whiteCount };
    }

    // Check if a given position (r,c) is within board bounds
    public static boolean isValidPosition(int r, int c) {
        return r >= 0 && r < BOARD_SIZE && c >= 0 && c < BOARD_SIZE;
    }

    // Generate all candidate moves for the given player at the current state.
    // Returns a list of Move objects representing either drops or moves.
    public List<Move> getCandidates(int player) {
        List<Move> candidates = new ArrayList<>();
        int[] counts = countPieces();
        int totalDrops = counts[0] + counts[1];
        if (totalDrops < TOTAL_DROPS) {
            // --- Drop phase: consider empty cells adjacent to existing pieces (neighbor heuristic)
            Set<Position> searchArea = new HashSet<>();
            if (totalDrops > 0) {
                // If the board is not empty, add all empty neighbors of existing pieces to the search area
                for (int r = 0; r < BOARD_SIZE; r++) {
                    for (int c = 0; c < BOARD_SIZE; c++) {
                        if (grid[r][c] != EMPTY) {
                            for (int[] dir : ADJACENT_DIRECTIONS) {
                                int nr = r + dir[0];
                                int nc = c + dir[1];
                                if (isValidPosition(nr, nc)) {
                                    searchArea.add(new Position(nr, nc));
                                }
                            }
                        }
                    }
                }
            }
            if (searchArea.isEmpty()) {
                // If no pieces on board (first move), use the center and its vicinity as the search area
                int center = BOARD_SIZE / 2;
                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        int nr = center + dr;
                        int nc = center + dc;
                        if (isValidPosition(nr, nc)) {
                            searchArea.add(new Position(nr, nc));
                        }
                    }
                }
            }
            // For each position in the search area, if it's empty, consider it as a drop move
            for (Position pos : searchArea) {
                if (grid[pos.r][pos.c] == EMPTY) {
                    candidates.add(Move.drop(pos.r, pos.c));
                }
            }
        } else {
            // --- Move phase: consider moving any piece of the current player to an adjacent empty cell
            for (int r = 0; r < BOARD_SIZE; r++) {
                for (int c = 0; c < BOARD_SIZE; c++) {
                    if (grid[r][c] == player) {
                        // For each piece belonging to the player, check all adjacent cells
                        for (int[] dir : ADJACENT_DIRECTIONS) {
                            int nr = r + dir[0];
                            int nc = c + dir[1];
                            if (isValidPosition(nr, nc) && grid[nr][nc] == EMPTY) {
                                Move move = Move.move(r, c, nr, nc);
                                // Avoid duplicate moves in the list
                                if (!candidates.contains(move)) {
                                    candidates.add(move);
                                }
                            }
                        }
                    }
                }
            }
        }
        return candidates;
    }

    // Place a piece on the board (for drop moves)
    public void placePiece(int r, int c, int player) {
        grid[r][c] = player;
    }

    // Move a piece from (r1,c1) to (r2,c2) (for move phase actions)
    public void movePiece(int r1, int c1, int r2, int c2) {
        grid[r2][c2] = grid[r1][c1];
        grid[r1][c1] = EMPTY;
    }

    // Check if placing or moving a piece at position (r,c) for the given player causes a win (five in a row)
    public boolean checkWin(int r, int c, int player) {
        for (int[] dir : WIN_DIRECTIONS) {
            int dr = dir[0], dc = dir[1];
            int count = 1;  // count includes the stone at (r,c)
            // Check in the forward direction (dr, dc)
            int nr = r + dr, nc = c + dc;
            while (isValidPosition(nr, nc) && grid[nr][nc] == player) {
                count++;
                nr += dr;
                nc += dc;
            }
            // Check in the opposite direction (-dr, -dc)
            nr = r - dr;
            nc = c - dc;
            while (isValidPosition(nr, nc) && grid[nr][nc] == player) {
                count++;
                nr -= dr;
                nc -= dc;
            }
            if (count >= 5) {
                return true;
            }
        }
        return false;
    }

    // Get the value at a specific board cell (r,c): returns EMPTY, BLACK, or WHITE
    public int getCell(int r, int c) {
        return grid[r][c];
    }
}
