/*
 * Copyright (C) 2016 Johan Dykstrom
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package se.dykstrom.ronja.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.apache.commons.lang3.ArrayUtils;
import org.junit.jupiter.params.provider.Arguments;
import se.dykstrom.ronja.common.model.Color;
import se.dykstrom.ronja.common.model.Move;
import se.dykstrom.ronja.common.model.Position;
import se.dykstrom.ronja.common.model.Square;
import se.dykstrom.ronja.common.parser.CanParser;
import se.dykstrom.ronja.common.parser.FenParser;
import se.dykstrom.ronja.common.parser.IllegalMoveException;
import se.dykstrom.ronja.common.parser.MoveParser;
import se.dykstrom.ronja.engine.core.AttackGenerator;
import se.dykstrom.ronja.engine.core.FullMoveGenerator;
import se.dykstrom.ronja.test.NaiveGenerator.Direction;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.dykstrom.ronja.common.model.Piece.KNIGHT;
import static se.dykstrom.ronja.common.model.Piece.PAWN;
import static se.dykstrom.ronja.common.model.Square.C1_IDX;
import static se.dykstrom.ronja.common.model.Square.C2_IDX;
import static se.dykstrom.ronja.common.model.Square.C3_IDX;
import static se.dykstrom.ronja.common.model.Square.C4_IDX;
import static se.dykstrom.ronja.common.model.Square.C5_IDX;
import static se.dykstrom.ronja.common.model.Square.C7_IDX;
import static se.dykstrom.ronja.common.model.Square.C8_IDX;
import static se.dykstrom.ronja.common.model.Square.D2_IDX;
import static se.dykstrom.ronja.common.model.Square.D4_IDX;
import static se.dykstrom.ronja.common.model.Square.D5_IDX;
import static se.dykstrom.ronja.common.model.Square.D6_IDX;
import static se.dykstrom.ronja.common.model.Square.E1_IDX;
import static se.dykstrom.ronja.common.model.Square.E2_IDX;
import static se.dykstrom.ronja.common.model.Square.E4_IDX;
import static se.dykstrom.ronja.common.model.Square.E5_IDX;
import static se.dykstrom.ronja.common.model.Square.E6_IDX;
import static se.dykstrom.ronja.common.model.Square.E7_IDX;
import static se.dykstrom.ronja.common.model.Square.E8_IDX;
import static se.dykstrom.ronja.common.model.Square.F3_IDX;
import static se.dykstrom.ronja.common.model.Square.F6_IDX;
import static se.dykstrom.ronja.common.model.Square.G1_IDX;
import static se.dykstrom.ronja.common.model.Square.G8_IDX;
import static se.dykstrom.ronja.common.model.Square.H2_IDX;
import static se.dykstrom.ronja.common.model.Square.H3_IDX;

/**
 * An abstract base test case for all {@code se.dykstrom.ronja} test cases.
 *
 * @author Johan Dykstrom
 */
public abstract class AbstractTestCase {

    // Single moves
    protected static final int MOVE_E2E4 = Move.create(PAWN, E2_IDX, E4_IDX);
    protected static final int MOVE_D2D4 = Move.create(PAWN, D2_IDX, D4_IDX);
    protected static final int MOVE_C2C4 = Move.create(PAWN, C2_IDX, C4_IDX);
    protected static final int MOVE_H2H3 = Move.create(PAWN, H2_IDX, H3_IDX);
    protected static final int MOVE_E7E5 = Move.create(PAWN, E7_IDX, E5_IDX);
    protected static final int MOVE_E7E6 = Move.create(PAWN, E7_IDX, E6_IDX);
    protected static final int MOVE_C7C5 = Move.create(PAWN, C7_IDX, C5_IDX);
    protected static final int MOVE_G1F3 = Move.create(KNIGHT, G1_IDX, F3_IDX);
    protected static final int MOVE_F3G1 = Move.create(KNIGHT, F3_IDX, G1_IDX);
    protected static final int MOVE_G8F6 = Move.create(KNIGHT, G8_IDX, F6_IDX);
    protected static final int MOVE_F6G8 = Move.create(KNIGHT, F6_IDX, G8_IDX);
    protected static final int MOVE_E1G1 = Move.createCastling(E1_IDX, G1_IDX);
    protected static final int MOVE_E1C1 = Move.createCastling(E1_IDX, C1_IDX);
    protected static final int MOVE_E8G8 = Move.createCastling(E8_IDX, G8_IDX);
    protected static final int MOVE_E8C8 = Move.createCastling(E8_IDX, C8_IDX);
    protected static final int MOVE_E4D5 = Move.createCapture(PAWN, E4_IDX, D5_IDX, PAWN);
    protected static final int MOVE_D5E4 = Move.createCapture(PAWN, D5_IDX, E4_IDX, PAWN);
    protected static final int MOVE_D5C4 = Move.createCapture(PAWN, D5_IDX, C4_IDX, PAWN);
    protected static final int MOVE_E5D6 = Move.createEnPassant(E5_IDX, D6_IDX);
    protected static final int MOVE_D4C3 = Move.createEnPassant(D4_IDX, C3_IDX);

    // Move sequences
    protected static final String[] MOVE_START            = { };
    protected static final String[] MOVE_E4               = { "e2e4" };
    protected static final String[] MOVE_E4_C5            = { "e2e4", "c7c5" };
    protected static final String[] MOVE_E4_C5_KE2        = { "e2e4", "c7c5", "e1e2" };
    protected static final String[] MOVE_E4_C5_NF3        = { "e2e4", "c7c5", "g1f3" };
    protected static final String[] MOVE_E4_C5_NF3_NC6    = { "e2e4", "c7c5", "g1f3", "b8c6" };
    protected static final String[] MOVE_E4_C5_NF3_NC6_D4 = { "e2e4", "c7c5", "g1f3", "b8c6", "d2d4" };
    protected static final String[] MOVE_E4_E5_NF3        = { "e2e4", "e7e5", "g1f3" };
    protected static final String[] MOVE_E4_E5_D4_D5      = { "e2e4", "e7e5", "d2d4", "d7d5" };
    protected static final String[] MOVE_D4_E5_E4_D5      = { "d2d4", "e7e5", "e2e4", "d7d5" };
    protected static final String[] MOVE_SCHOLARS_MATE    = { "e2e4", "e7e5", "f1c4", "f8c5", "d1h5", "g8f6", "h5f7" };

    // FEN positions resulting from specific move sequences
    protected static final String FEN_START             = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    protected static final String FEN_E4                = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1";
    protected static final String FEN_E4_C5             = "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq c6 0 2";
    protected static final String FEN_E4_C5_KE2         = "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPPKPPP/RNBQ1BNR b kq - 1 2";
    protected static final String FEN_E4_C5_NF3         = "rnbqkbnr/pp1ppppp/8/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2";
    protected static final String FEN_E4_C5_NF3_NC6     = "r1bqkbnr/pp1ppppp/2n5/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3";
    protected static final String FEN_E4_C5_NF3_NC6_D4  = "r1bqkbnr/pp1ppppp/2n5/2p5/3PP3/5N2/PPP2PPP/RNBQKB1R b KQkq d3 0 3";
    protected static final String FEN_E4_E5             = "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2";
    protected static final String FEN_E4_E5_BC4         = "rnbqkbnr/pppp1ppp/8/4p3/2B1P3/8/PPPP1PPP/RNBQK1NR b KQkq - 1 2";
    protected static final String FEN_E4_E5_BC4_BA3     = "rnbqk1nr/pppp1ppp/8/4p3/2B1P3/b7/PPPP1PPP/RNBQK1NR w KQkq - 2 3";
    protected static final String FEN_E4_E5_BC4_BA3_B4  = "rnbqk1nr/pppp1ppp/8/4p3/1PB1P3/b7/P1PP1PPP/RNBQK1NR b KQkq b3 0 3";
    protected static final String FEN_E4_E5_QG4_QH4     = "rnb1kbnr/pppp1ppp/8/4p3/4P1Qq/8/PPPP1PPP/RNB1KBNR w KQkq - 0 1";
    protected static final String FEN_E4_E5_QG4_QH4_NF3 = "rnb1kbnr/pppp1ppp/8/4p3/4P1Qq/5N2/PPPP1PPP/RNB1KB1R b KQkq - 0 1";
    protected static final String FEN_E4_E6             = "rnbqkbnr/pppp1ppp/4p3/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2";
    protected static final String FEN_SCHOLARS_MATE     = "rnbqk2r/pppp1Qpp/5n2/2b1p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4";

    // FEN positions that test a specific property
    // Pawn captures
    protected static final String FEN_PC_E4D5          = "rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 1";
    protected static final String FEN_PC_D5E4_D5C4     = "rnbqkbnr/ppp1pppp/8/3p4/2P1P3/8/PP1P1PPP/RNBQKBNR b KQkq c3 0 1";
    protected static final String FEN_PC_E4D5_C4D5     = "rnb1kbnr/ppp1pppp/3q4/3p4/2P1P3/8/PP1P1PPP/RNBQKBNR w KQkq - 1 2";

    // En passant captures
    protected static final String FEN_WEP_E5D6          = "rnbqkbnr/ppp2ppp/4p3/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 3";
    protected static final String FEN_BEP_D4C3          = "rnbqkbnr/ppp1pppp/8/4P3/2Pp4/8/PP1P1PPP/RNBQKBNR b KQkq c3 0 3";

    // Promotion moves
    protected static final String FEN_WP_D7D8_OR_D7C8   = "rnb2bnr/1ppPkppp/5q2/p3p3/3P4/8/PPP2PPP/RNBQKBNR w KQ - 1 6";
    protected static final String FEN_BP_A2A1           = "rnbqkbnr/p1pppppp/8/8/1P6/2N5/pRPPPPPP/2BQKBNR b Kkq - 1 5";
    protected static final String FEN_WP_E7F8           = "rnb1kbnr/3pPppp/1q6/ppp5/8/8/PPP1PPPP/RNBQKBNR w KQkq - 1 5";
    protected static final String FEN_BP_B2A1           = "rnbqkbnr/1ppppppp/8/8/2B1P3/2N2N2/PpPP1PPP/R1BQ1RK1 b kq - 1 5";

    // Castling moves
    protected static final String FEN_WKC_OK            = "rnbqk2r/pppp1ppp/5n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4";
    protected static final String FEN_BKC_OK            = "rnbqk2r/ppp2ppp/3bpn2/8/2B5/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 5";
    protected static final String FEN_WKC_NOK_K         = "rnbqk2r/pppp1ppp/5n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w - - 8 6";
    protected static final String FEN_BKC_NOK_K         = "rnbqk2r/pppp1ppp/5n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQ1K1R b - - 9 6";
    protected static final String FEN_WKC_NOK_P         = "rnbqk1nr/pppp1ppp/8/2b1p3/2B1P3/8/PPPP1PPP/RNBQK1NR w KQkq - 6 5";
    protected static final String FEN_BKC_NOK_P         = "rnbqk1nr/pppp1ppp/8/2b1p3/2B1P3/8/PPPP1PPP/RNBQ1KNR b kq - 7 5";
    /** The castling right is set, but the rook is missing from its corner. */
    protected static final String FEN_WKC_NOK_NO_ROOK   = "rnbqk2r/pppp1ppp/5n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK3 w KQkq - 4 4";
    protected static final String FEN_BKC_NOK_NO_ROOK   = "rnbqk3/ppp2ppp/3bpn2/8/2B5/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 5";
    /** The king is in check, but the squares it moves across are free and not attacked. */
    protected static final String FEN_WKC_NOK_IN_CHECK  = "rnbqk2r/pppp1ppp/5n2/4p3/1bB1P3/5N2/PPP2PPP/RNBQK2R w KQkq - 0 1";
    protected static final String FEN_BKC_NOK_IN_CHECK  = "rnbqk2r/ppp2ppp/5n2/1B2p3/4P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 0 1";
    protected static final String FEN_WKC_NOK_C         = "rnbqk2r/pppp1ppp/8/4p3/2B1P3/BP2nN2/P1PP1PPP/RN1QK2R w KQkq - 3 6";
    protected static final String FEN_BKC_NOK_C         = "rnbqk2r/pppp1ppp/5n2/4p3/4P3/BP3N2/P1PP1PPP/RN1QKB1R b KQkq - 0 4";
    protected static final String FEN_WQC_OK            = "r3kbnr/pppqpppp/2n1b3/3p4/3P4/2N1B3/PPPQPPPP/R3KBNR w KQkq - 6 5";
    protected static final String FEN_BQC_OK            = "r3kbnr/ppp1qppp/2np4/1B2p3/4P1b1/2N2N2/PPPP1PPP/R1BQR1K1 b kq - 5 6";
    protected static final String FEN_WQC_OK_C_B1       = "r1bq1rk1/pppp1ppp/5n2/4p3/4P3/n1NP1Q2/P1PB1PPP/R3KBNR w KQ - 0 1";
    protected static final String FEN_BQC_OK_C_B8       = "r3kbnr/pp2pppp/2n1b3/2p5/5Q2/2N5/PPPP1PPP/R1B1KBNR b KQkq - 0 1";
    protected static final String FEN_WQC_NOK_K         = "r3kbnr/pppqpppp/2n1b3/3p4/3P4/2N1B3/PPPQPPPP/R3KBNR w - - 10 7";
    protected static final String FEN_BQC_NOK_K         = "r3kbnr/pppqpppp/2n1b3/3p4/3P4/2N1B3/PPPQPPPP/R2K1BNR b - - 11 7";
    protected static final String FEN_WQC_NOK_P         = "rn2kbnr/pppqpppp/4b3/3p4/3P4/4B3/PPPQPPPP/RN2KBNR w KQkq - 8 6";
    protected static final String FEN_BQC_NOK_P         = "rn2kbnr/pppqpppp/4b3/3p4/3P4/4B3/PPPQPPPP/RN1K1BNR b kq - 9 6";
    protected static final String FEN_WQC_NOK_C_C1      = "rnbq1rk1/pppp1ppp/5n2/4p3/4P3/2NP1Q2/PbPB1PPP/R3KBNR w KQ - 0 1";
    protected static final String FEN_BQC_NOK_C_C8      = "r3kbnr/ppp1pppp/1Nn1b3/8/8/8/PPPP1PPP/R1BQKBNR b KQkq - 0 1";

    // Captures on a rook's home square, which clear that rook's castling right
    /** All four rooks in their corners, with all castling rights. */
    protected static final String FEN_CORNER_ROOKS_W    = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1";
    protected static final String FEN_CORNER_ROOKS_B    = "r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1";
    /** A knight can capture a rook in its corner, with all castling rights. */
    protected static final String FEN_NXH8              = "r3k2r/8/6N1/8/8/8/8/R3K2R w KQkq - 0 1";
    protected static final String FEN_NXA8              = "r3k2r/8/1N6/8/8/8/8/R3K2R w KQkq - 0 1";
    protected static final String FEN_NXH1              = "r3k2r/8/8/8/8/6n1/8/R3K2R b KQkq - 0 1";
    protected static final String FEN_NXA1              = "r3k2r/8/8/8/8/1n6/8/R3K2R b KQkq - 0 1";
    /** After Nxh8 Rxh8, a different black rook stands on h8. */
    protected static final String FEN_SECOND_ROOK_H8    = "4k2r/8/6N1/7r/8/8/8/4K3 w k - 0 1";

    // Perft positions from the chessprogramming wiki. Position 1 is FEN_START.
    protected static final String FEN_PERFT_KIWIPETE    = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1";
    protected static final String FEN_PERFT_3           = "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1";
    protected static final String FEN_PERFT_4           = "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1";
    /** Position 4 with the colours swapped. It has the same perft counts as position 4. */
    protected static final String FEN_PERFT_4_MIRRORED  = "r2q1rk1/pP1p2pp/Q4n2/bbp1p3/Np6/1B3NBn/pPPP1PPP/R3K2R b KQ - 0 1";
    protected static final String FEN_PERFT_5           = "rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8";
    protected static final String FEN_PERFT_6           = "r4rk1/1pp1qppp/p1np1n2/2b1p1B1/2B1P1b1/P1NP1N2/1PP1QPPP/R4RK1 w - - 0 10";

    // Opening positions
    protected static final String FEN_OPENING_0         = "r2qkbnr/pppb1ppp/2np4/1B2p3/3PP3/5N2/PPP2PPP/RNBQK2R w KQkq - 1 5";
    protected static final String FEN_OPENING_1         = "r1bqkbnr/ppp2ppp/2n5/1B1pp3/4P3/5N2/PPPP1PPP/RNBQK2R w KQkq d6 0 4";
    protected static final String FEN_OPENING_2         = "rnbqkb1r/pppp1ppp/5n2/4p3/2P5/2N2N2/PP1PPPPP/R1BQKB1R b KQkq - 3 3";

    // Middle-game positions
    protected static final String FEN_MIDDLE_GAME_0     = "r3kb1r/pbpnqppp/1p2pn2/3p2B1/2PP4/2N1PN2/PPQ2PPP/2KR1B1R b kq - 3 8";
    // Danielsen-Gunnarsson, 2006
    protected static final String FEN_MIDDLE_GAME_1     = "R4rk1/1bq2pbp/2n2np1/1pp1p3/2N1PP2/2P2NPP/1P4B1/2B1QRK1 b - - 0 16";
    // treeless_druid-volhouder, 2015
    protected static final String FEN_MIDDLE_GAME_2     = "rn3qk1/pp4pb/1b3p1p/3p4/4nP2/1P2PNP1/PB1P2BP/2RQ1RK1 b - - 0 1";
    // Anand-Carlsen, 2013
    protected static final String FEN_MIDDLE_GAME_3     = "r3r1k1/2pn1pp1/1b1pqn1p/1p2p3/4P1NB/2PPN2P/1P3PP1/R2QR1K1 w - - 2 21";
    // Carlsen-Anand, 2013
    protected static final String FEN_MIDDLE_GAME_4     = "3qn1k1/1p1r1pp1/p1rPp2p/P7/2PR1P2/1P1R3P/3QN1P1/6K1 b - - 2 32";
    // Morphy-Karl/Isouard, 1858
    protected static final String FEN_MIDDLE_GAME_5     = "4kb1r/p2rqppp/5n2/1B2p1B1/4P3/1Q6/PPP2PPP/2K4R w k - 0 14";

    // End-game positions
    protected static final String FEN_END_GAME_0        = "5rn1/2pq1Bk1/3p1b1N/1p3P1Q/1P6/6P1/5P2/4R1K1 b - - 0 36";
    protected static final String FEN_END_GAME_1        = "4k3/8/8/3Bb3/8/8/8/4K3 w - - 4 3";
    protected static final String FEN_END_GAME_2        = "4k3/8/8/4b3/8/8/8/4K2B b - - 5 3";
    protected static final String FEN_END_GAME_3        = "8/8/p7/P1P4p/7P/3pNpk1/1p2b3/4K3 w - - 0 51";

    // A sequence of positions leading to white being back rank checkmated
    protected static final String FEN_CHECKMATE_1_0     = "r7/1p3pkp/2p3p1/5n2/5B2/8/1P3PPP/6K1 b - - 0 17";
    protected static final String FEN_CHECKMATE_1_1     = "8/1p3pkp/2p3p1/5n2/5B2/8/1P3PPP/r5K1 w - - 1 18";
    protected static final String FEN_CHECKMATE_1_2     = "8/1p3pkp/2p3p1/5n2/8/8/1P3PPP/r1B3K1 b - - 2 18";
    protected static final String FEN_CHECKMATE_1_3     = "8/1p3pkp/2p3p1/5n2/8/8/1P3PPP/2r3K1 w - - 0 19";

    // A sequence of positions leading to black being checkmated in a smothered mate (Timman-Short, 1990)
    protected static final String FEN_CHECKMATE_2_0     = "4r1k1/2pRP1pp/2p5/p4pN1/5Qn1/q5P1/P3PP1P/6K1 w - - 0 26";
    protected static final String FEN_CHECKMATE_2_1     = "4r1k1/2pRP1pp/2p5/p4pN1/2Q3n1/q5P1/P3PP1P/6K1 b - - 1 26";
    protected static final String FEN_CHECKMATE_2_2     = "4r2k/2pRP1pp/2p5/p4pN1/2Q3n1/q5P1/P3PP1P/6K1 w - - 2 27";
    protected static final String FEN_CHECKMATE_2_3     = "4r2k/2pRPNpp/2p5/p4p2/2Q3n1/q5P1/P3PP1P/6K1 b - - 3 27";
    protected static final String FEN_CHECKMATE_2_4     = "4r1k1/2pRPNpp/2p5/p4p2/2Q3n1/q5P1/P3PP1P/6K1 w - - 4 28";
    protected static final String FEN_CHECKMATE_2_5     = "4r1k1/2pRP1pp/2p4N/p4p2/2Q3n1/q5P1/P3PP1P/6K1 b - - 5 28";
    protected static final String FEN_CHECKMATE_2_6     = "4r2k/2pRP1pp/2p4N/p4p2/2Q3n1/q5P1/P3PP1P/6K1 w - - 6 29";
    protected static final String FEN_CHECKMATE_2_7     = "4r1Qk/2pRP1pp/2p4N/p4p2/6n1/q5P1/P3PP1P/6K1 b - - 7 29";
    protected static final String FEN_CHECKMATE_2_8     = "6rk/2pRP1pp/2p4N/p4p2/6n1/q5P1/P3PP1P/6K1 w - - 8 30";
    protected static final String FEN_CHECKMATE_2_9     = "6rk/2pRPNpp/2p5/p4p2/6n1/q5P1/P3PP1P/6K1 b - - 9 30";

    // A sequence of positions leading to white being checkmated (ChessFree-Dykstrom, 2015)
    protected static final String FEN_CHECKMATE_3_0     = "r4rk1/pp2qp1p/2n3p1/6R1/1b3B1P/1P3Q2/b1P2PP1/2K2BNR b - - 0 15";
    protected static final String FEN_CHECKMATE_3_1     = "r4rk1/pp3p1p/2n3p1/6R1/1b3B1P/1P3Q2/b1P2PP1/2K1qBNR w - - 1 16";
    protected static final String FEN_CHECKMATE_3_2     = "r4rk1/pp3p1p/2n3p1/6R1/1b3B1P/1P6/b1P2PP1/2KQqBNR b - - 2 16";
    protected static final String FEN_CHECKMATE_3_3     = "r4rk1/pp3p1p/2n3p1/6R1/5B1P/bP6/b1P2PP1/2KQqBNR w - - 3 17";

    // A sequence of moves leading to a forced draw
    protected static final String FEN_DRAW_1_0          = "8/k1P5/p7/P7/7r/1R3B2/PP2PP2/K7 b - - 0 1";
    protected static final String FEN_DRAW_1_1          = "8/k1P5/p7/P7/8/1R3B2/PP2PP2/K6r w - - 1 2";
    protected static final String FEN_DRAW_1_2          = "8/k1P5/p7/P7/8/1R6/PP2PP2/K6B b - - 0 2";

    // Another sequence of moves leading to a draw
    protected static final String FEN_DRAW_2_0          = "8/kP6/8/8/4K3/8/3B3p/8 w - - 0 1";
    protected static final String FEN_DRAW_2_1          = "1Q6/k7/8/8/4K3/8/3B3p/8 b - - 0 1";
    protected static final String FEN_DRAW_2_2          = "1k6/8/8/8/4K3/8/3B3p/8 w - - 0 2";
    protected static final String FEN_DRAW_2_3          = "1k6/8/8/8/4KB2/8/7p/8 b - - 1 2";
    protected static final String FEN_DRAW_2_4          = "8/1k6/8/8/4KB2/8/7p/8 w - - 1 3";
    protected static final String FEN_DRAW_2_5          = "8/1k6/8/8/4K3/8/7B/8 b - - 0 3";

    // Other positions
    /** A white bishop captures in the corner. */
    protected static final String FEN_CAPTURE_IN_CORNER = "r2qkbnr/p1pb1ppp/2Bp4/1p2p3/3PP3/5N2/PPPQ1PPP/RNB1K2R w KQkq - 0 7";
    /** A white queen placed in the corner. */
    protected static final String FEN_QUEEN_IN_CORNER   = "4k3/8/8/8/K7/8/8/7Q w - - 0 1";
    /** A black queen surrounded by 8 enemy pieces. */
    protected static final String FEN_EIGHT_CAPTURES    = "rnb1kbnr/pppp1ppp/4p3/8/8/1BPN2P1/PPqPPP1P/RNBQK2R b KQkq - 0 1";
    /** Many captures for white. */
    protected static final String FEN_MANY_CAPTURES     = "3R4/pN6/R2r1k1p/1N4p1/2N5/8/PP5Q/1K1R4 w - - 0 1";
    /** Two black queens with some squares are reachable by both queens. */
    protected static final String FEN_TWO_QUEENS        = "5r1k/4Q2p/2q5/p5B1/1pBPP3/5qP1/1P5P/6K1 b - - 0 1";
    /** Just one bishop and the kings. */
    protected static final String FEN_ONE_BISHOP        = "8/8/8/8/4k3/4b3/4K3/8 w - - 0 1";
    /** One bishop each, both on light squares. A dead draw. */
    protected static final String FEN_BISHOPS_LIGHT     = "4k3/5b2/8/8/2B5/8/8/4K3 w - - 0 1";
    /** One bishop each, both on dark squares. A dead draw. */
    protected static final String FEN_BISHOPS_DARK      = "4kb2/8/8/8/8/8/8/2B1K3 w - - 0 1";
    /** Three white and two black bishops, all on dark squares. A dead draw. */
    protected static final String FEN_MANY_BISHOPS_DARK = "3b3k/8/1b6/6B1/8/4B3/8/2B1K3 w - - 0 1";
    /** One bishop each, on squares of opposite colours. Mate is possible. */
    protected static final String FEN_BISHOPS_OPPOSITE  = "4k3/5b2/8/8/8/8/8/2B1K3 w - - 0 1";
    /** A white bishop against a black knight. Mate is possible. */
    protected static final String FEN_BISHOP_VS_KNIGHT  = "4k3/5n2/8/8/8/8/8/2B1K3 w - - 0 1";
    /** White has two bishops on squares of opposite colours. Mate is possible. */
    protected static final String FEN_BISHOP_PAIR       = "4k3/8/8/8/8/8/8/2B1KB2 w - - 0 1";
    /** Black is check mated. Moves can be generated, but will be rejected by the Evaluator. */
    protected static final String FEN_CHECKMATE_0       = "1n1Rkb1r/p4ppp/4q3/4p1B1/4P3/8/PPP2PPP/2K5 b k - 1 17";
    /** An empty board. */
    protected static final String FEN_ILLEGAL_0         = "8/8/8/8/8/8/8/8 w KQkq - 0 1";
    /** Possible fork for white. */
    protected static final String FEN_FORK_0            = "r1b1k1nr/ppppbppp/2n5/1N6/4q3/2P5/PP1PBPPP/R1BQK2R w KQkq - 0 1";
    protected static final String FEN_FORK_1            = "rn1q1rk1/pp4pb/1bp1pp1p/3p4/2PNnP2/1P2PNP1/PB1P2BP/R2Q1RK1 w - - 0 1";
    /**
     * A position where there are several moves that lead to non-quiet positions,
     * e.g. Qxe5+ and Bxa4. Best move is Nc6.
     */
    protected static final String FEN_NON_QUIET         = "r3k1nr/ppqb1ppp/1b2p3/3pP3/Pn6/2P2N2/1Q3PPP/RNB1KB1R b KQkq - 1 11";
    /** A position where Rxb2 which leads to stalemate is best for white. */
    protected static final String FEN_STALEMATE_BEST    = "k7/8/K7/P7/8/8/Rp6/8 w - - 0 1";
    /** Black is stalemated. */
    protected static final String FEN_STALEMATED        = "7k/5Q2/6K1/8/8/8/8/8 b - - 0 1";
    /** Black is stalemated, with the king on the north edge. */
    protected static final String FEN_STALEMATED_E8     = "4k3/4P3/4K3/8/8/8/8/8 b - - 0 1";
    /** White is stalemated, with the king on the south edge. */
    protected static final String FEN_STALEMATED_E1     = "8/8/8/8/8/4k3/4p3/4K3 w - - 0 1";
    /** Black is stalemated, with the king on the east edge. The squares a3-a5 across the board are free. */
    protected static final String FEN_STALEMATED_H4     = "8/8/8/8/5KPk/1R6/8/8 b - - 0 1";
    /** Black is stalemated, with the king on the west edge. The squares h2 and h4 across the board are free. */
    protected static final String FEN_STALEMATED_A4     = "8/8/8/8/kPK5/6R1/8/8 b - - 0 1";
    /** Not stalemate. The black king on the north edge can only move to f7. */
    protected static final String FEN_ONE_ESCAPE_E8     = "4k3/4P3/3K4/8/8/8/8/8 b - - 0 1";
    /** Not stalemate. The black king in the corner can only move to g8. */
    protected static final String FEN_ONE_ESCAPE_H8     = "7k/8/6K1/8/8/8/P7/8 b - - 0 1";
    /** Not stalemate. The black king cannot move, but the pawn on a3 can. */
    protected static final String FEN_PAWN_CAN_MOVE     = "4k3/4P3/4K3/8/8/p7/8/8 b - - 0 1";
    /** Both white knights reach d5, but the black bishop on b4 pins the knight on c3. */
    protected static final String FEN_PINNED_KNIGHT     = "4k3/8/8/8/1b3N2/2N5/8/4K3 w - - 0 1";
    /** White has nine queens and all other pieces, against a bare black king. White to move. */
    protected static final String FEN_MAX_MATERIAL_WHITE = "k7/8/8/8/8/QQQQQQQQ/QRRBBNNK/8 w - - 0 1";
    /** Black has nine queens and all other pieces, against a bare white king. Black to move. */
    protected static final String FEN_MAX_MATERIAL_BLACK = "8/qrrbbnnk/qqqqqqqq/8/8/8/8/K7 b - - 0 1";

    /**
     * Asserts that all given {@code squares} are empty in the given {@code position}.
     */
    protected static void assertEmpty(Position position, long... squares) {
        for (long square : squares) {
            assertEquals(0,  position.getPiece(square));
            assertNull(position.getColor(square));
        }
    }

    /**
     * Asserts that {@code square} contains a piece of type {@code piece} and {@code color} in the given {@code position}.
     */
    protected static void assertPiece(Position position, long square, Color color, int piece) {
        assertEquals(piece, position.getPiece(square));
        assertEquals(color, position.getColor(square));
    }

    /**
     * Asserts that the move generator has generated at least the given moves.
     * There may be other moves as well, but those are not checked.
     * 
     * @param moveGenerator The move generator to check.
     * @param expectedMoves The moves to check.
     */
    protected static void assertGeneratedMoves(FullMoveGenerator moveGenerator, int... expectedMoves) {
        int moveIndex = moveGenerator.getMoveIndex();
        int[][] actualMoves = moveGenerator.moves;
        
        List<Integer> expectedMoveList = asList(ArrayUtils.toObject(expectedMoves));
        List<Integer> actualMoveList = asList(ArrayUtils.toObject(actualMoves[0])).subList(0, moveIndex);

        assertTrue(actualMoveList.containsAll(expectedMoveList));
    }

    /**
     * Asserts that the move generator has generated exactly the given moves, in any order.
     * A failure shows {@code position} in FEN, and both lists of moves in CAN.
     *
     * @param expectedMoves The moves to expect.
     * @param moveGenerator The move generator to check.
     * @param position The position that the moves were generated for.
     */
    protected static void assertExactlyGeneratedMoves(List<Integer> expectedMoves, FullMoveGenerator moveGenerator, Position position) {
        List<Integer> expectedMoveList = expectedMoves.stream().sorted().toList();
        List<Integer> actualMoveList = Arrays.stream(moveGenerator.moves[0], 0, moveGenerator.getMoveIndex()).sorted().boxed().toList();

        assertEquals(expectedMoveList, actualMoveList, () -> FenParser.format(position)
                + ": expected moves " + expectedMoveList.stream().map(CanParser::format).toList()
                + " but generated " + actualMoveList.stream().map(CanParser::format).toList());
    }

    /**
     * Returns a position with no pieces, no castling rights and no 'en passant' square,
     * and with {@code activeColor} to move. The attack bitboards are empty.
     */
    protected static Position emptyPosition(Color activeColor) {
        return new Position(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0).withActiveColor(activeColor);
    }

    /**
     * Returns {@code position} with the attack bitboards computed from its pieces.
     * The position must have both kings.
     */
    protected static Position withAttackBitboards(Position position) {
        AttackGenerator attackGenerator = new AttackGenerator();
        return position.withAttackBitboards(attackGenerator.getAttackedSquares(Color.WHITE, position),
                                            attackGenerator.getAttackedSquares(Color.BLACK, position));
    }

    /**
     * Returns every way to fill the given squares of {@code position}, where each square is
     * empty, holds a white knight, or holds a black knight. That is 3^n positions for n squares.
     */
    protected static List<Position> blockerPatterns(Position position, List<Integer> squares) {
        List<Position> patterns = List.of(position);
        for (int index : squares) {
            long square = Square.indexToId(index);
            List<Position> extended = new ArrayList<>();
            for (Position pattern : patterns) {
                extended.add(pattern);
                extended.add(pattern.withPieceAndColor(square, KNIGHT, Color.WHITE));
                extended.add(pattern.withPieceAndColor(square, KNIGHT, Color.BLACK));
            }
            patterns = extended;
        }
        return patterns;
    }

    /**
     * Returns the arguments for a sliding blocker test: a colour, the name of the square that the
     * sliding piece stands on, and one of the given directions. The squares are the four corners,
     * which have rays of seven squares, and d4 and e5, which have shorter rays in every direction.
     * A corner has no ray in some directions, and those combinations are left out.
     */
    protected static Stream<Arguments> blockerRaysFor(List<Direction> directions) {
        List<Arguments> arguments = new ArrayList<>();
        for (Color color : Color.values()) {
            for (String origin : List.of("a1", "h1", "a8", "h8", "d4", "e5")) {
                for (Direction direction : directions) {
                    if (!NaiveGenerator.ray(Square.nameToIndex(origin), direction).isEmpty()) {
                        arguments.add(Arguments.of(color, origin, direction));
                    }
                }
            }
        }
        return arguments.stream();
    }

    /**
     * Returns a bitboard of the squares that the given moves go to.
     */
    protected static long toSquares(List<Integer> moves) {
        return moves.stream().mapToLong(Move::getTo).reduce(0, (a, b) -> a | b);
    }

    /**
     * Parses an array of move strings and returns an array of actual moves.
     * This method assumes that the moves are made from the start position.
     *
     * @param moves An array of moves in string format to convert.
     * @return The array of converted moves.
     * @throws IllegalMoveException If there was an illegal move.
     */
    protected static int[] parseMoves(String[] moves) throws IllegalMoveException {
        var result = new int[moves.length];
        var position = Position.START;

        for (int i = 0; i < moves.length; i++) {
            result[i] = MoveParser.parse(moves[i], position);
            position = position.withMove(result[i]);
        }

        return result;
    }
}
