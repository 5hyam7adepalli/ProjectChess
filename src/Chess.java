// File: Chess.java
// Compile: javac Chess.java
// Run:     java Chess

import java.util.*;

public class Chess {
    public static void main(String[] args) {
        new Game().start();
    }
}

enum Color { WHITE, BLACK }

enum PieceType { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }

class Piece {
    PieceType type;
    Color color;
    Piece(PieceType t, Color c) { type = t; color = c; }
    @Override
    public String toString() {
        char ch;
        switch (type) {
            case KING: ch = 'K'; break;
            case QUEEN: ch = 'Q'; break;
            case ROOK: ch = 'R'; break;
            case BISHOP: ch = 'B'; break;
            case KNIGHT: ch = 'N'; break;
            case PAWN: ch = 'P'; break;
            default: ch = '?';
        }
        return (color == Color.WHITE) ? String.valueOf(ch) : String.valueOf(Character.toLowerCase(ch));
    }
}

class Board {
    Piece[][] b = new Piece[8][8]; // [rank][file] using 0..7 with rank0 = 8th rank? We'll map so that 0 -> rank 8 (row 0 prints as 8)
    Board() { setup(); }
    void setup() {
        // Clear
        for (int r = 0; r < 8; r++) Arrays.fill(b[r], null);
        // Pawns
        for (int f = 0; f < 8; f++) {
            b[6][f] = new Piece(PieceType.PAWN, Color.WHITE); // white pawns at rank 2 -> our row 6
            b[1][f] = new Piece(PieceType.PAWN, Color.BLACK); // black pawns at rank 7 -> row 1
        }
        // Rooks
        b[7][0] = new Piece(PieceType.ROOK, Color.WHITE);
        b[7][7] = new Piece(PieceType.ROOK, Color.WHITE);
        b[0][0] = new Piece(PieceType.ROOK, Color.BLACK);
        b[0][7] = new Piece(PieceType.ROOK, Color.BLACK);
        // Knights
        b[7][1] = new Piece(PieceType.KNIGHT, Color.WHITE);
        b[7][6] = new Piece(PieceType.KNIGHT, Color.WHITE);
        b[0][1] = new Piece(PieceType.KNIGHT, Color.BLACK);
        b[0][6] = new Piece(PieceType.KNIGHT, Color.BLACK);
        // Bishops
        b[7][2] = new Piece(PieceType.BISHOP, Color.WHITE);
        b[7][5] = new Piece(PieceType.BISHOP, Color.WHITE);
        b[0][2] = new Piece(PieceType.BISHOP, Color.BLACK);
        b[0][5] = new Piece(PieceType.BISHOP, Color.BLACK);
        // Queens
        b[7][3] = new Piece(PieceType.QUEEN, Color.WHITE);
        b[0][3] = new Piece(PieceType.QUEEN, Color.BLACK);
        // Kings
        b[7][4] = new Piece(PieceType.KING, Color.WHITE);
        b[0][4] = new Piece(PieceType.KING, Color.BLACK);
    }

    void printBoard(Color turn, String whiteName, String blackName) {
        System.out.println();
        for (int r = 0; r < 8; r++) {
            int rank = 8 - r;
            System.out.print(rank + " ");
            for (int f = 0; f < 8; f++) {
                Piece p = b[r][f];
                String s = (p == null) ? "." : p.toString();
                System.out.print(s + " ");
            }
            System.out.println();
        }
        System.out.println("  a b c d e f g h");
        System.out.println("Turn: " + (turn == Color.WHITE ? whiteName + " (White)" : blackName + " (Black)"));
    }

    Piece get(int r, int f) { return b[r][f]; }
    void set(int r, int f, Piece p) { b[r][f] = p; }
    Board copy() {
        Board c = new Board();
        for (int r=0;r<8;r++) for (int f=0;f<8;f++) c.b[r][f] = (this.b[r][f]==null)?null:new Piece(this.b[r][f].type, this.b[r][f].color);
        return c;
    }

    // find king position for a color; returns int[2] {r,f} or null if not found
    int[] findKing(Color color) {
        for (int r=0;r<8;r++) for (int f=0;f<8;f++) {
            Piece p = b[r][f];
            if (p!=null && p.type==PieceType.KING && p.color==color) return new int[]{r,f};
        }
        return null;
    }
}

class MoveParser {
    // input like "e2e4" (4 chars) optionally with spaces; returns int[]{rFrom,fFrom,rTo,fTo} or null
    static int[] parse(String s) {
        s = s.trim().toLowerCase().replaceAll("\\s+","");
        if (s.equals("quit") || s.equals("q")) return null;
        if (s.length() != 4) return null;
        char f1 = s.charAt(0), r1 = s.charAt(1), f2 = s.charAt(2), r2 = s.charAt(3);
        if (f1<'a' || f1>'h' || f2<'a' || f2>'h' || r1<'1' || r1>'8' || r2<'1' || r2>'8') return null;
        int fromFile = f1 - 'a';
        int fromRank = 8 - (r1 - '0'); // r1 '1' -> rank index 7 ; but we used row mapping where row0 is rank8
        int toFile = f2 - 'a';
        int toRank = 8 - (r2 - '0');
        return new int[]{fromRank, fromFile, toRank, toFile};
    }
}

class Validator {
    // returns true if player of 'color' may move piece from (r1,f1) to (r2,f2) on board 'board'
    static boolean isLegalMove(Board board, Color color, int r1, int f1, int r2, int f2) {
        Piece p = board.get(r1,f1);
        if (p == null) return false;
        if (p.color != color) return false;
        if (r1==r2 && f1==f2) return false;
        Piece target = board.get(r2,f2);
        if (target != null && target.color == color) return false; // cannot capture own piece

        // Check piece movement rules
        boolean movePatternOk = movementPattern(board, p, r1, f1, r2, f2);
        if (!movePatternOk) return false;

        // Simulate move to ensure own king not left in check
        Board copy = board.copy();
        copy.set(r2,f2, copy.get(r1,f1));
        copy.set(r1,f1, null);

        if (isInCheck(copy, color)) return false; // move leaves player in check -> illegal

        return true;
    }

    static boolean movementPattern(Board board, Piece p, int r1, int f1, int r2, int f2) {
        int dr = r2 - r1;
        int df = f2 - f1;
        switch (p.type) {
            case KING:
                if (Math.max(Math.abs(dr), Math.abs(df)) == 1) return true;
                // castling not implemented
                return false;
            case QUEEN:
                if (isStraightOrDiag(dr, df)) return clearPath(board, r1, f1, r2, f2);
                return false;
            case ROOK:
                if (dr==0 || df==0) return clearPath(board, r1, f1, r2, f2);
                return false;
            case BISHOP:
                if (Math.abs(dr) == Math.abs(df)) return clearPath(board, r1, f1, r2, f2);
                return false;
            case KNIGHT:
                if ((Math.abs(dr)==2 && Math.abs(df)==1) || (Math.abs(dr)==1 && Math.abs(df)==2)) return true;
                return false;
            case PAWN:
                return pawnCanMove(board, p.color, r1, f1, r2, f2);
            default:
                return false;
        }
    }

    static boolean isStraightOrDiag(int dr, int df) {
        return dr==0 || df==0 || Math.abs(dr)==Math.abs(df);
    }

    static boolean clearPath(Board board, int r1, int f1, int r2, int f2) {
        int dr = Integer.signum(r2 - r1);
        int df = Integer.signum(f2 - f1);
        int r = r1 + dr, f = f1 + df;
        while (r != r2 || f != f2) {
            if (board.get(r,f) != null) return false;
            r += dr; f += df;
        }
        return true;
    }

    static boolean pawnCanMove(Board board, Color color, int r1, int f1, int r2, int f2) {
        int dir = (color == Color.WHITE) ? -1 : 1; // white moves up the row indices decreasing (because white at row7)
        int startRow = (color == Color.WHITE) ? 6 : 1;
        Piece target = board.get(r2,f2);
        int dr = r2 - r1, df = f2 - f1;
        // Single step forward
        if (df == 0 && dr == dir && target == null) return true;
        // Double from start
        if (df == 0 && dr == 2*dir && r1 == startRow && target == null) {
            // must ensure square in between is empty
            if (board.get(r1 + dir, f1) == null) return true;
        }
        // Captures
        if (Math.abs(df) == 1 && dr == dir && target != null && target.color != color) return true;
        // en-passant not implemented
        return false;
    }

    // Check detection: return true if color's king is under attack
    static boolean isInCheck(Board board, Color color) {
        int[] kingPos = board.findKing(color);
        if (kingPos == null) return false; // king captured -> not meaningful; but treat as not in check
        int kr = kingPos[0], kf = kingPos[1];
        // For all opponent pieces, if they attack (kr,kf) -> check
        for (int r=0;r<8;r++) for (int f=0;f<8;f++) {
            Piece p = board.get(r,f);
            if (p==null || p.color == color) continue;
            if (attacksSquare(board, r,f, kr,kf)) return true;
        }
        return false;
    }

    // Similar to movementPattern but attacker may capture king: some pawn rules differ (pawn attacks diagonally only)
    static boolean attacksSquare(Board board, int r1, int f1, int r2, int f2) {
        Piece p = board.get(r1,f1);
        if (p==null) return false;
        int dr = r2 - r1, df = f2 - f1;
        switch (p.type) {
            case KING:
                return Math.max(Math.abs(dr), Math.abs(df)) == 1;
            case QUEEN:
                if (isStraightOrDiag(dr, df)) return clearPath(board, r1, f1, r2, f2);
                return false;
            case ROOK:
                if (dr==0 || df==0) return clearPath(board, r1, f1, r2, f2);
                return false;
            case BISHOP:
                if (Math.abs(dr) == Math.abs(df)) return clearPath(board, r1, f1, r2, f2);
                return false;
            case KNIGHT:
                if ((Math.abs(dr)==2 && Math.abs(df)==1) || (Math.abs(dr)==1 && Math.abs(df)==2)) return true;
                return false;
            case PAWN:
                int dir = (p.color == Color.WHITE) ? -1 : 1;
                if (dr == dir && Math.abs(df) == 1) return true;
                return false;
            default:
                return false;
        }
    }
}

class Game {
    Board board;
    Color turn;
    String whiteName = "White";
    String blackName = "Black";
    Scanner sc = new Scanner(System.in);

    void start() {
        System.out.println("=== Console Chess ===");
        System.out.print("Enter name for White player: ");
        String w = sc.nextLine().trim();
        if (!w.isEmpty()) whiteName = w;
        System.out.print("Enter name for Black player: ");
        String b = sc.nextLine().trim();
        if (!b.isEmpty()) blackName = b;

        board = new Board();
        turn = Color.WHITE;
        board.printBoard(turn, whiteName, blackName);

        while (true) {
            System.out.print("Enter move (e.g., e2e4) or 'quit': ");
            String line = sc.nextLine().trim();
            if (line.equalsIgnoreCase("quit") || line.equalsIgnoreCase("q")) {
                System.out.println("Game aborted.");
                break;
            }
            int[] parsed = MoveParser.parse(line);
            if (parsed == null) {
                System.out.println("Invalid input format. Use e2e4.");
                continue;
            }
            int r1 = parsed[0], f1 = parsed[1], r2 = parsed[2], f2 = parsed[3];
            Piece p = board.get(r1,f1);
            if (p == null) {
                System.out.println("No piece at the source square.");
                continue;
            }
            if (p.color != turn) {
                System.out.println("That's not your piece.");
                continue;
            }
            boolean legal = Validator.isLegalMove(board, turn, r1,f1,r2,f2);
            if (!legal) {
                System.out.println("Illegal move.");
                continue;
            }
            Piece captured = board.get(r2,f2);
            board.set(r2,f2, board.get(r1,f1));
            board.set(r1,f1, null);

            // Announce capture
            if (captured != null) {
                System.out.println("Captured: " + captured.toString());
                if (captured.type == PieceType.KING) {
                    System.out.println("King captured! " + ((turn==Color.WHITE)?whiteName:blackName) + " wins!");
                    board.printBoard(turn, whiteName, blackName);
                    break;
                }
            }

            // Announce check if opponent in check
            Color opp = (turn == Color.WHITE) ? Color.BLACK : Color.WHITE;
            if (Validator.isInCheck(board, opp)) {
                System.out.println("Check to " + ((opp==Color.WHITE)?whiteName:blackName) + "!");
            }

            // Switch turn
            turn = opp;
            board.printBoard(turn, whiteName, blackName);
        }
    }
}
