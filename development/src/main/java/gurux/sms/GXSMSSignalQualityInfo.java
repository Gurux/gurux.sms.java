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
 * SMS info keep information from state of modem.
 *
 * @author Gurux Ltd.
 *
 */
public class GXSMSSignalQualityInfo {

    /**
     * Received Signal Strength Indication.
     */
    private int rssi;
    /**
     * Bit Error Rate.
     */
    private int ber;

    /**
     * Constructor.
     */
    GXSMSSignalQualityInfo() {

    }

    /**
     * Get Received Signal Strength Indication.
     *
     * @return Received Signal Strength Indication.
     */
    public final int getRssi() {
        return rssi;
    }

    /**
     * Set Received Signal Strength Indication.
     *
     * @param value
     *            Received Signal Strength Indication.
     *
     */
    final void setRssi(final int value) {
        rssi = value;
    }

    /**
     * Set Bit Error Rate.
     *
     * @return Bit Error Rate.
     */
    public final int getBer() {
        return ber;
    }

    /**
     * Set Bit Error Rate.
     *
     * @param value
     *            Bit Error Rate.
     *
     */
    final void setBer(final int value) {
        ber = value;
    }

}
