package ICS4U1.Connect5;

import java.util.Scanner;

public class GameEngine {
    private Board board;
    private int totalMoves;
    private int firstPlayer;  // stores which player is first: Board.BLACK or Board.WHITE

    public GameEngine() {
        this.board = new Board();
        this.totalMoves = 0;
    }

    // Start the interactive game loop
    public void startGame() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Welcome to Gomoku (Five-in-a-Row)!");
        // Prompt user for who goes first
        while (true) {
            System.out.print("Choose first player (1: You (White O) first, 2: AI (Black X) first, q: quit): ");
            String choice = scanner.nextLine().trim();
            if (choice.equals("q")) {
                System.out.println("Game over.");
                scanner.close();
                return;
            }
            if (choice.equals("1") || choice.equals("2")) {
                firstPlayer = choice.equals("1") ? Board.WHITE : Board.BLACK;
                break;
            }
            System.out.println("Invalid input. Please enter 1, 2, or q.");
        }

        System.out.println("You are White (O), AI is Black (X).");
        System.out.println("Commands: drop a piece -> `d r c`, move a piece -> `m r1 c1 r2 c2`. Enter 'analyze' to analyze the current board, or 'q' to quit.");

        // Main game loop
        while (true) {
            // Print the current board state
            printBoard(null);

            // Determine phase and counts
            int[] counts = board.countPieces();
            int blackCount = counts[0];
            int whiteCount = counts[1];
            int totalDrops = blackCount + whiteCount;

            // 1. Check for draw due to move limit
            if (totalMoves >= Board.MAX_MOVES_NO_WIN) {
                System.out.println("Game over: move limit reached, it's a draw.");
                break;
            }
            // 2. Check for a win on the board (for any player)
            boolean winFound = false;
            int winnerColor = Board.EMPTY;
            for (int r = 0; r < Board.BOARD_SIZE; r++) {
                for (int c = 0; c < Board.BOARD_SIZE; c++) {
                    if (board.getCell(r, c) != Board.EMPTY && board.checkWin(r, c, board.getCell(r, c))) {
                        winFound = true;
                        winnerColor = board.getCell(r, c);
                        break;
                    }
                }
                if (winFound) break;
            }
            if (winFound) {
                // Print final board and announce the winner
                printBoard(null);
                String winner = (winnerColor == Board.BLACK ? "AI (X)" : "You (O)");
                System.out.println(winner + " win!");
                break;
            }

            // 3. Determine whose turn it is (which player is current) based on phase and turn order
            int currentPlayer;
            if (totalDrops < Board.TOTAL_DROPS) {
                // Drop phase turn logic
                if (firstPlayer == Board.WHITE && whiteCount == 0) {
                    currentPlayer = Board.WHITE;
                } else if (firstPlayer == Board.BLACK && blackCount == 0) {
                    currentPlayer = Board.BLACK;
                } else if (firstPlayer == Board.BLACK) {
                    // Black goes first: if Black has not played more pieces than White, it's Black's turn; otherwise White's turn
                    currentPlayer = (blackCount <= whiteCount ? Board.BLACK : Board.WHITE);
                } else {
                    // White goes first
                    currentPlayer = (blackCount >= whiteCount ? Board.WHITE : Board.BLACK);
                }
            } else {
                // Move phase turn logic: Black starts move phase, then alternate strictly
                currentPlayer = ((totalMoves - Board.TOTAL_DROPS) % 2 == 0 ? Board.BLACK : Board.WHITE);
            }

            if (currentPlayer == Board.BLACK) {
                // AI's turn (Black)
                System.out.println("\nAI (X) is thinking...");
                Board.Move aiMove = AIPlayer.findBestMoveWithAnalysis(board, AIPlayer.DEFAULT_SEARCH_DEPTH);
                if (aiMove == null) {
                    // No move available (draw or stalemate)
                    System.out.println("AI finds no moves. It's a draw. Game over.");
                    break;
                }
                // Execute the AI's chosen move
                if (aiMove.type == Board.ActionType.DROP) {
                    board.placePiece(aiMove.r1, aiMove.c1, Board.BLACK);
                    System.out.println("AI places at: " + aiMove.r1 + " " + aiMove.c1);
                } else {
                    board.movePiece(aiMove.r1, aiMove.c1, aiMove.r2, aiMove.c2);
                    System.out.println("AI moves: (" + aiMove.r1 + "," + aiMove.c1 + ") -> (" + aiMove.r2 + "," + aiMove.c2 + ")");
                }
                totalMoves++;
            } else {
                // Human player's turn (White)
                System.out.print("\nYour move (enter command or 'analyze'): ");
                String input = scanner.nextLine().trim();
                if (input.equalsIgnoreCase("q")) {
                    System.out.println("Game over.");
                    break;
                }
                if (input.equalsIgnoreCase("analyze")) {
                    // Provide analysis without making a move
                    AIPlayer.findBestMoveWithAnalysis(board, AIPlayer.DEFAULT_SEARCH_DEPTH);
                    continue;  // still the player's turn after analysis
                }
                // Parse and execute the player's command
                String[] parts = input.split("\\s+");
                if (parts.length == 0) {
                    continue;
                }
                if (parts[0].equals("d") && parts.length == 3) {
                    // Drop command: d r c
                    try {
                        int r = Integer.parseInt(parts[1]);
                        int c = Integer.parseInt(parts[2]);
                        if (!Board.isValidPosition(r, c) || board.getCell(r, c) != Board.EMPTY) {
                            System.out.println("Invalid drop position. Try again.");
                            continue;
                        }
                        board.placePiece(r, c, Board.WHITE);
                        System.out.println("You placed at: " + r + " " + c);
                        totalMoves++;
                        if (board.checkWin(r, c, Board.WHITE)) {
                            printBoard(null);
                            System.out.println("You (O) win!");
                            break;
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid input format. Please enter numbers for coordinates.");
                        continue;
                    }
                } else if (parts[0].equals("m") && parts.length == 5) {
                    // Move command: m r1 c1 r2 c2
                    try {
                        int r1 = Integer.parseInt(parts[1]);
                        int c1 = Integer.parseInt(parts[2]);
                        int r2 = Integer.parseInt(parts[3]);
                        int c2 = Integer.parseInt(parts[4]);
                        if (!Board.isValidPosition(r1, c1) || !Board.isValidPosition(r2, c2)) {
                            System.out.println("Coordinates out of board range.");
                            continue;
                        }
                        if (board.getCell(r1, c1) != Board.WHITE || board.getCell(r2, c2) != Board.EMPTY) {
                            System.out.println("Invalid move. The source must be your piece and the destination must be empty.");
                            continue;
                        }
                        board.movePiece(r1, c1, r2, c2);
                        System.out.println("You moved: (" + r1 + "," + c1 + ") -> (" + r2 + "," + c2 + ")");
                        totalMoves++;
                        if (board.checkWin(r2, c2, Board.WHITE)) {
                            printBoard(null);
                            System.out.println("You (O) win!");
                            break;
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid input format. Please enter numbers for coordinates.");
                        continue;
                    }
                } else {
                    System.out.println("Invalid command format. Please try again.");
                    continue;
                }
            }
        }
        scanner.close();
    }

    // Utility method to print the board. If a recommended move is provided, mark it with special symbols.
    public void printBoard(Board.Move recommendedMove) {
        char emptyChar = '.';
        char blackChar = 'X';
        char whiteChar = 'O';
        char starChar = '★';    // marks a recommended drop position
        char circleChar = '●';  // marks positions involved in a recommended move
        // Print column indices
        System.out.print("  ");
        for (int c = 0; c < Board.BOARD_SIZE; c++) {
            System.out.print(c + " ");
        }
        System.out.println();
        // Print each row with row index and symbols
        for (int r = 0; r < Board.BOARD_SIZE; r++) {
            System.out.print(r + " ");
            for (int c = 0; c < Board.BOARD_SIZE; c++) {
                char ch;
                if (board.getCell(r, c) == Board.BLACK) {
                    ch = blackChar;
                } else if (board.getCell(r, c) == Board.WHITE) {
                    ch = whiteChar;
                } else {
                    ch = emptyChar;
                }
                // Overlay recommended move markers if applicable
                if (recommendedMove != null) {
                    if (recommendedMove.type == Board.ActionType.DROP && r == recommendedMove.r1 && c == recommendedMove.c1) {
                        ch = starChar;
                    } else if (recommendedMove.type == Board.ActionType.MOVE) {
                        if ((r == recommendedMove.r1 && c == recommendedMove.c1) || (r == recommendedMove.r2 && c == recommendedMove.c2)) {
                            ch = circleChar;
                        }
                    }
                }
                System.out.print(ch + " ");
            }
            System.out.println();
        }
    }
}
