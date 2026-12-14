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
public class GXSMSBatteryInfo {

    /**
     * Battery capacity.
     */
    private int batteryCapacity;
    /**
     * Average power consumption.
     */
    private int averagePowerConsumption;

    /**
     * Constructor.
     */
    GXSMSBatteryInfo() {

    }

    /**
     * Gets battery capacity.
     *
     * Battery capacity 0, 20, 40, 60, 80, 100 percent of remaining capacity (6
     * steps) 0 indicates that either the battery is exhausted or the capacity
     * value is not available.
     *
     * @return Battery capacity
     */
    public final int getBatteryCapacity() {
        return batteryCapacity;
    }

    /**
     * Sets battery capacity.
     *
     * @param value
     *            battery capacity.
     */
    final void setBatteryCapacity(final int value) {
        batteryCapacity = value;
    }

    /**
     * Gets average power consumption. Average power consumption i mA.
     *
     * @return Average power consumption.
     */
    public final int getAveragePowerConsumption() {
        return averagePowerConsumption;
    }

    /**
     * Sets average power consumption. Average power consumption i mA.
     *
     * @param value
     *            average power consumption.
     */
    final void setAveragePowerConsumption(final int value) {
        averagePowerConsumption = value;
    }

}
