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

package se.dykstrom.ronja.common.model;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * This class holds the state of one chess game: its positions, its moves and its result.
 * It knows nothing about who plays the game.
 *
 * @author Johan Dykstrom
 */
public class Game {

    /** The initial capacity of the move and position history. The history grows when it fills up. */
    private static final int INITIAL_CAPACITY = 500;

    /** The current chess board position. This is the last one of the stored positions. */
    private Position position;

    /** All moves made in this game. */
    private int[] moves = new int[INITIAL_CAPACITY];

    /** Index to keep track of the number of stored moves. */
    private int moveIndex;

    /**
     * All historic positions in this game. Every element is allocated in advance and belongs to this
     * game. Making a move overwrites the next element, so the search does not allocate any positions.
     */
    private Position[] positions = createPositions(INITIAL_CAPACITY);

    /** Index to keep track of the number of stored positions. */
    private int positionIndex;

    /** The game result, or "*" if the game has not yet ended. */
    private String result = "*";

    /** The date and time the game started. */
    private LocalDateTime startTime = LocalDateTime.now();

    /**
     * The number of the first move in the game. Normally 1, but can be something else
     * if the game has been setup using the setboard command.
     */
    private int startMoveNumber;

    // ------------------------------------------------------------------------

    /**
     * Creates a new game that starts now, in the normal start position.
     */
    public Game() {
        setPosition(Position.start());
    }

    /**
     * Makes the given move, and updates game data.
     */
    public void makeMove(int move) {
        if (moveIndex == moves.length || positionIndex == positions.length) {
            growHistory(2 * Math.max(moves.length, positions.length));
        }
        Position next = positions[positionIndex];
        next.makeMoveFromPosition(position, move);
        position = next;
        positionIndex++;

        moves[moveIndex++] = move;
    }

    /**
     * Unmakes the last move that was made, and updates game data.
     *
     * @throws IllegalStateException If no move has been made since the start position.
     */
    public void unmakeMove() {
        if (positionIndex <= 1) {
            throw new IllegalStateException("no move to unmake in the start position");
        }
        moveIndex--;

        positionIndex--;
        position = positions[positionIndex - 1];
    }

    /**
     * Grows the move and position history to hold at least {@code capacity} entries.
     */
    private void growHistory(int capacity) {
        moves = Arrays.copyOf(moves, Math.max(capacity, moves.length));

        int oldLength = positions.length;
        positions = Arrays.copyOf(positions, Math.max(capacity, oldLength));
        fillWithPositions(positions, oldLength);
    }

    private static Position[] createPositions(int length) {
        Position[] positions = new Position[length];
        fillWithPositions(positions, 0);
        return positions;
    }

    /**
     * Allocates a position for each element from {@code fromIndex} to the end of the array.
     */
    private static void fillWithPositions(Position[] positions, int fromIndex) {
        for (int i = fromIndex; i < positions.length; i++) {
            positions[i] = Position.empty();
        }
    }

    /**
     * Returns the number of stored positions in this game, including the start position.
     */
    public int getPositionCount() {
        return positionIndex;
    }

    /**
     * Returns the stored position with the given index, where index 0 is the start position.
     * The rules in {@link #getPosition()} apply to the returned position too.
     */
    public Position getPositionAt(int index) {
        return positions[index];
    }

    /**
     * Sets the array of historical moves.
     */
    public void setMoves(int[] moves) {
        growHistory(moves.length);
        System.arraycopy(moves, 0, this.moves, 0, moves.length);
        moveIndex = moves.length;
    }

    /**
     * Returns the array of historical moves.
     */
    public int[] getMoves() {
        return Arrays.copyOf(moves, moveIndex);
    }

    /**
     * Sets the current position and the start position of the game to the given position.
     * Also resets the lists of historical positions and moves. The game stores a copy,
     * so later changes to the given position do not affect the game.
     *
     * @param newPosition The position to set.
     */
    public void setPosition(Position newPosition) {
        position = positions[0];
        position.copyFrom(newPosition);
        positionIndex = 1;
        startMoveNumber = position.getFullMoveNumber();

        moveIndex = 0;
    }

    /**
     * Returns the current position. The returned position belongs to this game, so the caller must not
     * change it. It stays the same while moves are made after it, but once its own move has been unmade,
     * the next move overwrites it. Use {@link Position#copy()} to keep it for longer than that.
     */
    public Position getPosition() {
        return position;
    }

    /**
     * Returns the position in which this game started. Normally the initial position.
     * The rules in {@link #getPosition()} apply to the returned position too.
     */
    public Position getStartPosition() {
        return positions[0];
    }

    /**
     * Returns the number of the first move in the game.
     */
    public int getStartMoveNumber() {
        return startMoveNumber;
    }

    /**
     * Sets the result of the game.
     */
    public void setResult(String result) {
        this.result = result;
    }

    /**
     * Returns the result of the game.
     */
    public String getResult() {
        return result;
    }

    /**
     * Sets the start date/time of the game.
     */
    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    /**
     * Returns the start date/time of the game.
     */
    public LocalDateTime getStartTime() {
        return startTime;
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        if (result.equals("*")) {
            builder.append("Move ").append(position.getFullMoveNumber()).append(", ");
            builder.append(position.getActiveColor()).append(" to move\n");
        } else {
            builder.append("Result ").append(result).append("\n");
        }
        builder.append(position);
        return builder.toString();
    }
}
