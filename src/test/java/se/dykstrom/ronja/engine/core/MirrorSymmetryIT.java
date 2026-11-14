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
package se.dykstrom.ronja.engine.core;

/**
 * Checks the mirror symmetry properties for many games. Only `mvn verify` runs this class.
 * {@link MirrorSymmetryTest} checks the same properties for few games in `mvn test`.
 *
 * @author Johan Dykstrom
 */
class MirrorSymmetryIT extends MirrorSymmetryProperties {

    @Override
    protected int tries() {
        return 9500;
    }

    @Override
    protected int searchTries() {
        return 1500;
    }
}
