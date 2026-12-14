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

package gurux.sms;

/**
 * SMS info keep information from memory capacity.
 *
 * @author Gurux Ltd.
 *
 */
public class GXSMSMemoryInfo {

    /**
     * SMSs in memory.
     */
    private int count;
    /**
     * Maximum SMS count.
     */
    private int maximum;

    /**
     * Constructor.
     */
    GXSMSMemoryInfo() {

    }

    /**
     * Gets amount of SMSs in memory.
     *
     * @return Battery capacity
     */
    public final int getCount() {
        return count;
    }

    /**
     * Sets amount of SMSs in memory.
     *
     * @param value
     *            battery capacity.
     */
    final void setCount(final int value) {
        count = value;
    }

    /**
     * Get maximum SMS count.
     *
     * @return Maximum SMS count.
     */
    public final int getMaximum() {
        return maximum;
    }

    /**
     * Set maximum SMS count.
     *
     * @param value
     *            Maximum SMS count.
     *
     */
    final void setMaximum(final int value) {
        maximum = value;
    }

}
