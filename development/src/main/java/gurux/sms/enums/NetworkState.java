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
 * Status of SMS network.
 */
public enum NetworkState {
    /**
     * Not registered, ME is not currently searching for a new operator at which
     * to register.
     */
    NOT_REGISTERED,

    /**
     * Registered to home network.
     */
    HOME,

    /**
     * Not registered, but ME is currently searching for a new operator at which
     * to register.
     */
    SEARCHING,

    /**
     * Registration is denied.
     */
    DENIED,

    /**
     * Network status is unknown.
     */
    UNKNOWN,

    /**
     * Registered, roaming.
     */
    ROAMING;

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
    public static NetworkState forValue(final int value) {
        return values()[value];
    }
}