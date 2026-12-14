// --------------------------------------------------------------------------
// Gurux Ltd
//
// Copyright (c) Gurux Ltd.
//
// This file is part of Gurux Device Framework.
//
// Commit: $Format:%H$
// Date:   $Format:%cI$
//
// This software is available under either of the following licenses:
//
// 1. GNU General Public License, version 2 only (GPL-2.0-only).
//    See the LICENSE file included with this distribution.
//
// 2. A commercial license granted by Gurux Ltd under a separate written
//    agreement. Use under this option requires a valid commercial license
//    and is governed by the terms of that agreement.
//
// If you have not obtained a commercial license from Gurux Ltd,
// use of this software is governed by GPL-2.0-only.
//
// Commercial licensing: https://www.gurux.fi/
//
// SPDX-License-Identifier: GPL-2.0-only OR LicenseRef-Gurux-Commercial
// --------------------------------------------------------------------------

package gurux.sms.enums;

/**
 * SMS Message memory type.
 */
public enum MemoryType {
    /**
     * SMS Message memory type is unknown.
     */
    UNKNOWN(-1),

    /**
     * SIM's Memory is used.
     */
    SIM(0),

    /**
     * Phone's memory is used.
     */
    PHONE(1);

    /**
     * Integer value of enumerator.
     */
    private int intValue;

    /**
     * Collection of enumerator values.
     */
    private static java.util.HashMap<Integer, MemoryType> mappings;

    /**
     * Returns collection of enumerator values.
     *
     * @return Enumerator values.
     */
    private static java.util.HashMap<Integer, MemoryType> getMappings() {
        if (mappings == null) {
            synchronized (MemoryType.class) {
                if (mappings == null) {
                    mappings = new java.util.HashMap<Integer, MemoryType>();
                }
            }
        }
        return mappings;
    }

    /**
     * Constructor.
     *
     * @param value
     *            Integer value of enumerator.
     */
    MemoryType(final int value) {
        intValue = value;
        getMappings().put(value, this);
    }

    /**
     * Get integer value for enumerator.
     *
     * @return Enumerator integer value.
     */
    public int getValue() {
        return intValue;
    }

    /**
     * Returns enumerator value from an integer value.
     *
     * @param value
     *            Integer value.
     * @return Enumeration value.
     */
    public static MemoryType forValue(final int value) {
        return getMappings().get(value);
    }
}