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
 * Enumerates used message code types for short message services.
 *
 * @author Gurux Ltd.
 *
 */
public enum MessageCodeType {
    /**
     * 7 Bits data is used. Default. Note Max 160 characters.
     */
    BITS_7(0), /**
                * 8 Bits data is used.
                */
    BITS_8(4), /**
                * UNICODE is used. Note Max 80 characters.
                */
    UNICODE(8);

    /**
     * Integer value of enumerator.
     */
    private int intValue;

    /**
     * Collection of enumerator values.
     */
    private static java.util.HashMap<Integer, MessageCodeType> mappings;

    /**
     * Returns collection of enumerator values.
     *
     * @return Enumerator values.
     */
    private static java.util.HashMap<Integer, MessageCodeType> getMappings() {
        if (mappings == null) {
            synchronized (MessageCodeType.class) {
                if (mappings == null) {
                    mappings =
                            new java.util.HashMap<Integer, MessageCodeType>();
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
    MessageCodeType(final int value) {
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
    public static MessageCodeType forValue(final int value) {
        return getMappings().get(value);
    }
}