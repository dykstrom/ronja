/*
 * Copyright (C) 2026 Johan Dykstrom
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

import java.util.function.LongSupplier;

/**
 * A clock for tests that returns a time in milliseconds. The time starts at 0, and
 * each call to {@link #getAsLong()} adds a fixed step before it returns the time.
 * The clock can switch to a larger step after a given number of calls.
 */
public final class FakeClock implements LongSupplier {

    private final long step;
    private final int callsBeforeSwitch;
    private final long stepAfterSwitch;

    private long time;
    private int calls;

    /**
     * Creates a clock that adds {@code step} on every call.
     */
    public FakeClock(final long step) {
        this(step, Integer.MAX_VALUE, step);
    }

    /**
     * Creates a clock that adds {@code step} on each of the first {@code callsBeforeSwitch}
     * calls, and {@code stepAfterSwitch} on every call after that.
     */
    public FakeClock(final long step, final int callsBeforeSwitch, final long stepAfterSwitch) {
        this.step = step;
        this.callsBeforeSwitch = callsBeforeSwitch;
        this.stepAfterSwitch = stepAfterSwitch;
    }

    @Override
    public long getAsLong() {
        calls++;
        time += (calls <= callsBeforeSwitch) ? step : stepAfterSwitch;
        return time;
    }

    /**
     * Returns the number of times the clock has been read.
     */
    public int calls() {
        return calls;
    }
}
