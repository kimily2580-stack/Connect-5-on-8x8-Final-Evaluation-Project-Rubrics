package ICS4U1.Connect5;

import java.util.*;

public class AIPlayerSmart {
    public static final int DEFAULT_SEARCH_DEPTH = 4;  // default depth for minimax search

    // Evaluate the board and return a heuristic score from Black's perspective.
    // Positive score = advantage for Black, negative score = advantage for White.
    public static double evaluateBoard(Board board) {
        double blackSum = 0.0;
        double whiteSum = 0.0;
        boolean whiteThreat = false;
        int size = Board.BOARD_SIZE;
        // Evaluate all lines of length 5 on the board
        // Horizontal lines:
        outer:
        for (int r = 0; r < size; r++) {
            for (int c = 0; c <= size - 5; c++) {
                int[] line = new int[5];
                for (int i = 0; i < 5; i++) {
                    line[i] = board.getCell(r, c + i);
                }
                int bScore = scoreLine(line, Board.BLACK);
                int wScore = scoreLine(line, Board.WHITE);
                blackSum += bScore;
                whiteSum += wScore;
                if (wScore >= 10000) {  // White has a 4-in-a-row (or open four) threat
                    whiteThreat = true;
                    break outer;
                }
            }
        }
        // Vertical lines:
        if (!whiteThreat) {
            outer:
            for (int c = 0; c < size; c++) {
                for (int r = 0; r <= size - 5; r++) {
                    int[] line = new int[5];
                    for (int i = 0; i < 5; i++) {
                        line[i] = board.getCell(r + i, c);
                    }
                    int bScore = scoreLine(line, Board.BLACK);
                    int wScore = scoreLine(line, Board.WHITE);
                    blackSum += bScore;
                    whiteSum += wScore;
                    if (wScore >= 10000) {
                        whiteThreat = true;
                        break outer;
                    }
                }
            }
        }
        // Diagonal (down-right) lines:
        if (!whiteThreat) {
            outer:
            for (int r = 0; r <= size - 5; r++) {
                for (int c = 0; c <= size - 5; c++) {
                    int[] line = new int[5];
                    for (int i = 0; i < 5; i++) {
                        line[i] = board.getCell(r + i, c + i);
                    }
                    int bScore = scoreLine(line, Board.BLACK);
                    int wScore = scoreLine(line, Board.WHITE);
                    blackSum += bScore;
                    whiteSum += wScore;
                    if (wScore >= 10000) {
                        whiteThreat = true;
                        break outer;
                    }
                }
            }
        }
        // Diagonal (down-left) lines:
        if (!whiteThreat) {
            outer:
            for (int r = 0; r <= size - 5; r++) {
                for (int c = 4; c < size; c++) {
                    int[] line = new int[5];
                    for (int i = 0; i < 5; i++) {
                        line[i] = board.getCell(r + i, c - i);
                    }
                    int bScore = scoreLine(line, Board.BLACK);
                    int wScore = scoreLine(line, Board.WHITE);
                    blackSum += bScore;
                    whiteSum += wScore;
                    if (wScore >= 10000) {
                        whiteThreat = true;
                        break outer;
                    }
                }
            }
        }
        // If an immediate White threat is detected, return a very large negative score to force blocking
        if (whiteThreat) {
            return -1e9;  // Extremely large negative number
        }
        // Otherwise, combine Black and White scores with defense weight
        double totalScore = blackSum - whiteSum;
        totalScore += blackSum;
        totalScore -= whiteSum * Board.DEFENSE_WEIGHT;
        return totalScore;
    }

    // Score a line (array of 5 cells) for a given player. Higher scores for longer sequences.
    private static int scoreLine(int[] line, int player) {
        int score = 0;
        int consecutive = 0;  // count of consecutive stones for 'player'
        int block = 0;        // tracks whether the sequence is blocked at the ends (0 = not blocked on this end, 1 = one end blocked, 2 = both ends blocked)
        for (int x : line) {
            if (x == player) {
                consecutive++;
            } else {
                if (consecutive > 0) {
                    // We reached the end of a sequence of player's stones
                    if (consecutive >= 5) {
                        score += 100000;
                    } else if (consecutive == 4) {
                        score += (block == 0 ? 10000 : 1000);
                    } else if (consecutive == 3) {
                        score += (block == 0 ? 1000 : 100);
                    } else if (consecutive == 2) {
                        score += (block == 0 ? 100 : 10);
                    }
                    consecutive = 0;
                }
                // Update block status: if this cell is empty, the sequence has an open end; if it's opponent or boundary, it's a blocked end.
                if (x == Board.EMPTY) {
                    block = 1;
                } else {
                    block = 2;
                }
            }
        }
        // If the line ended with a consecutive sequence, evaluate it as well
        if (consecutive > 0) {
            if (consecutive >= 5) {
                score += 100000;
            } else if (consecutive == 4) {
                score += (block == 0 ? 10000 : 1000);
            } else if (consecutive == 3) {
                score += (block == 0 ? 1000 : 100);
            } else if (consecutive == 2) {
                score += (block == 0 ? 100 : 10);
            }
        }
        return score;
    }

    // Minimax search with alpha-beta pruning.
    // Returns the heuristic score of the best outcome for the current player.
    private static double minimax(Board board, int depth, double alpha, double beta, boolean maximizingPlayer, int totalMoves) {
        // If maximum depth reached, evaluate the board
        if (depth == 0) {
            return evaluateBoard(board);
        }
        // Check for a terminal win state
        for (int r = 0; r < Board.BOARD_SIZE; r++) {
            for (int c = 0; c < Board.BOARD_SIZE; c++) {
                int cell = board.getCell(r, c);
                if (cell != Board.EMPTY && board.checkWin(r, c, cell)) {
                    // If a win is present on the board, return a very high score for Black win or very low for White win.
                    if (cell == Board.BLACK) {
                        return 100000 + depth;  // add depth to prefer faster wins
                    } else {
                        return -100000 - depth;
                    }
                }
            }
        }
        // Check draw condition (move limit reached)
        if (totalMoves >= Board.MAX_MOVES_NO_WIN) {
            return 0;
        }
        // Generate all possible moves for the current player
        int currentPlayer = maximizingPlayer ? Board.BLACK : Board.WHITE;
        List<Board.Move> moves = board.getCandidates(currentPlayer);
        if (moves.isEmpty()) {
            // No moves available (stalemate)
            return 0;
        }

        if (maximizingPlayer) {
            // AI (Black) turn – maximize score
            double value = Double.NEGATIVE_INFINITY;
            for (Board.Move move : moves) {
                Board newBoard = new Board(board);  // copy board
                if (move.type == Board.ActionType.DROP) {
                    newBoard.placePiece(move.r1, move.c1, Board.BLACK);
                } else {
                    newBoard.movePiece(move.r1, move.c1, move.r2, move.c2);
                }
                double result = minimax(newBoard, depth - 1, alpha, beta, false, totalMoves + 1);
                value = Math.max(value, result);
                alpha = Math.max(alpha, value);
                if (alpha >= beta) {
                    break;  // beta cutoff
                }
            }
            return value;
        } else {
            // Opponent (White) turn – minimize score
            double value = Double.POSITIVE_INFINITY;
            for (Board.Move move : moves) {
                Board newBoard = new Board(board);
                if (move.type == Board.ActionType.DROP) {
                    newBoard.placePiece(move.r1, move.c1, Board.WHITE);
                } else {
                    newBoard.movePiece(move.r1, move.c1, move.r2, move.c2);
                }
                double result = minimax(newBoard, depth - 1, alpha, beta, true, totalMoves + 1);
                value = Math.min(value, result);
                beta = Math.min(beta, value);
                if (alpha >= beta) {
                    break;  // alpha cutoff
                }
            }
            return value;
        }
    }

    // Find the best move for the current player and print analysis information.
    // Returns the best move (or null if no moves available).
    public static Board.Move findBestMoveWithAnalysis(Board board, int depth) {
        int[] counts = board.countPieces();
        int blackCount = counts[0];
        int whiteCount = counts[1];
        int totalDrops = blackCount + whiteCount;
        // Determine whose turn it is: if equal pieces, it's Black's turn (Black goes first)
        int currentPlayer = (blackCount == whiteCount ? Board.BLACK : Board.WHITE);

        System.out.println("\n=== Board Analysis ===");
        System.out.println("Current board: Black (X) = " + blackCount + " pieces, White (O) = " + whiteCount + " pieces");
        if (totalDrops < Board.TOTAL_DROPS) {
            System.out.println("Phase: Drop Phase (" + totalDrops + "/" + Board.TOTAL_DROPS + " pieces placed)");
        } else {
            System.out.println("Phase: Move Phase");
        }
        System.out.println("Next to move: " + (currentPlayer == Board.BLACK ? "AI (Black X)" : "Player (White O)"));

        List<Board.Move> candidates = board.getCandidates(currentPlayer);
        if (candidates.isEmpty()) {
            System.out.println("No legal moves available. Game over.");
            return null;
        }
        System.out.println("Number of candidate moves: " + candidates.size());

        double bestScore = (currentPlayer == Board.BLACK ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY);
        Board.Move bestMove = null;
        // This list will store moves with their scores for sorting/printing
        List<MoveScore> candidateScores = new ArrayList<>();

        // Evaluate each candidate move using minimax
        for (Board.Move move : candidates) {
            Board newBoard = new Board(board);
            String description;
            if (move.type == Board.ActionType.DROP) {
                newBoard.placePiece(move.r1, move.c1, currentPlayer);
                description = "Drop(" + move.r1 + "," + move.c1 + ")";
            } else {
                newBoard.movePiece(move.r1, move.c1, move.r2, move.c2);
                description = "Move(" + move.r1 + "," + move.c1 + "->" + move.r2 + "," + move.c2 + ")";
            }
            double score;
            if (currentPlayer == Board.BLACK) {
                // If it's Black's turn, we want to maximize the score
                score = minimax(newBoard, depth - 1, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, false, totalDrops + 1);
                if (score > bestScore) {
                    bestScore = score;
                    bestMove = move;
                }
            } else {
                // White's turn (minimizing player in the search)
                score = minimax(newBoard, depth - 1, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, true, totalDrops + 1);
                if (score < bestScore) {
                    bestScore = score;
                    bestMove = move;
                }
            }
            candidateScores.add(new MoveScore(description, score));
        }

        // Sort moves by score: descending for Black (maximizing), ascending for White (minimizing)
        if (currentPlayer == Board.BLACK) {
            candidateScores.sort((a, b) -> Double.compare(b.score, a.score));
        } else {
            candidateScores.sort((a, b) -> Double.compare(a.score, b.score));
        }

        // Print the top 5 moves in the sorted order
        System.out.println("\n=== Recommended Moves (Top 5) ===");
        for (int i = 0; i < Math.min(5, candidateScores.size()); i++) {
            MoveScore ms = candidateScores.get(i);
            System.out.println((i + 1) + ". " + ms.description + " - Score: " + ms.score);
        }

        // Print the best move recommendation
        if (bestMove != null) {
            if (bestMove.type == Board.ActionType.DROP) {
                System.out.println("\n★ Best Move: Drop at (" + bestMove.r1 + ", " + bestMove.c1 + "), Score: " + bestScore);
            } else {
                System.out.println("\n★ Best Move: Move (" + bestMove.r1 + "," + bestMove.c1 + ") -> (" + bestMove.r2 + "," + bestMove.c2 + "), Score: " + bestScore);
            }
        }
        return bestMove;
    }

    // Helper class to store move descriptions and scores for sorting and display
    private static class MoveScore {
        String description;
        double score;
        MoveScore(String description, double score) {
            this.description = description;
            this.score = score;
        }
    }
}
