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
 * SMS Message Status.
 */
public enum MessageStatus {
    /**
     * Message is not read. New message.
     */
    NOT_READ,

    /**
     * Message is already read.
     */
    READ,

    /**
     * Message is not sent yet.
     */
    NOT_SENT,

    /**
     * Message is already sent.
     */
    SENT;

    /**
     * Get integer value for enumerator.
     *
     * @return Enumerator integer value.
     */
    public int getValue() {
        return this.ordinal();
    }

    /**
     * Returns enumerator value from an integer value.
     *
     * @param value
     *            Integer value.
     * @return Enumeration value.
     */
    public static MessageStatus forValue(final int value) {
        return values()[value];
    }
}