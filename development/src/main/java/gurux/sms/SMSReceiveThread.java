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

import gurux.common.ReceiveEventArgs;
import gurux.sms.enums.MessageStatus;

/**
 * This class handles received SMSs and send them to the media component.
 * 
 * @author Gurux Ltd.
 *
 */
class SMSReceiveThread extends Thread {
    /**
     * Parent component.
     */
    private final GXSMS parentMedia;

    /**
     * Constructor.
     * 
     * @param parent
     *            Parent component.
     */
    SMSReceiveThread(final GXSMS parent) {
        parentMedia = parent;
    }

    /**
     * Check are there new SMSs.
     * 
     * Stops on interruption without reporting intentional shutdown as an error.
     */
    public final void receive() {
        try {
            do {
                pollOnce();
                // CHECKSTYLE:OFF
                java.util.concurrent.TimeUnit.SECONDS.sleep(parentMedia.getSMSCheckInterval());
                // CHECKSTYLE:ON
            } while (!Thread.currentThread().isInterrupted());
        } catch (RuntimeException ex) {
            if (!Thread.currentThread().isInterrupted()) {
                parentMedia.notifyError(ex);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    /** {@inheritDoc} */
    @Override
    public final void run() {
        receive();
    }

    /** Polls and dispatches unread messages once; package visibility permits driver-free tests. */
    void pollOnce() {
        for (GXSMSMessage it : parentMedia.read()) {
            if (it.getStatus() == MessageStatus.NOT_READ) {
                try {
                    parentMedia.notifyReceived(new ReceiveEventArgs(it,
                            it.getPhoneNumber()));
                } catch (RuntimeException ex) {
                    parentMedia.notifyError(ex);
                }
            }
        }
    }
}
