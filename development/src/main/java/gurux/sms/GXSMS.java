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

import gurux.common.GXMediaBase;

import java.util.concurrent.CompletableFuture;

import java.io.StringReader;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;

import javax.swing.JFrame;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import gurux.common.IGXMediaListener;
import gurux.common.ReceiveEventArgs;
import gurux.common.ReceiveParameters;
import gurux.common.TraceEventArgs;
import gurux.common.enums.MediaState;
import gurux.common.enums.TraceLevel;
import gurux.common.enums.TraceTypes;
import gurux.io.BaudRate;
import gurux.io.Handshake;
import gurux.serial.GXSerial;
import gurux.io.Parity;
import gurux.io.StopBits;
import gurux.sms.enums.AvailableMediaSettings;
import gurux.sms.enums.MemoryType;
import gurux.sms.enums.MessageCodeType;
import gurux.sms.enums.MessageStatus;
import gurux.sms.enums.NetworkState;

/**
 * The GXSMS component determines methods that make the communication possible
 * using serial port connection.
 */
public class GXSMS extends GXMediaBase {

    /**
     * How long is waited before AT command is sent after connection is made.
     */
    static final int INITIALIZE_SLEEP = 100;
    /**
     * Initialized connection wait time.
     */
    static final int INITIALIZE_CONNECTION_WAIT_TIME = 30000;

    /**
     * Initialized command wait time.
     */
    static final int INITIALIZE_COMMAND_WAIT_TIME = 3000;

    /**
     * How long connection can take.
     */
    private int connectionWaitTime = INITIALIZE_CONNECTION_WAIT_TIME;

    /**
     * How long command reply can take.
     */
    private int commadWaitTime = INITIALIZE_COMMAND_WAIT_TIME;

    /**
     * PIN code.
     */
    private String pin;

    /**
     * Initialize commands for the modem..
     */
    private String[] initializeCommands;
    /**
     * Phone number where SMS messages are send in default.
     */
    private String phoneNumber;

    /** The modem owns framing and synchronous replies. */
    final ModemTransport transport = new ModemTransport();

    /** Passes raw serial input to the modem session. */
    final class ModemTransport extends GXSerial {
        /** AT responses are consumed as soon as the driver returns them. */
        @Override
        protected boolean collectTrailingBytes() {
            return false;
        }

        @Override
        protected void onSerialData(final ReceiveBuffer buffer, final byte[] data) {
            GXSMS.this.acceptInput(GXSMS.this.syncBase, null, data);
        }

        @Override
        protected void onSerialError(final RuntimeException error) {
            GXSMS.this.dispatchError(error);
        }
    }

    /**
     * Trace level.
     */
    private TraceLevel trace = TraceLevel.OFF;

    /**
     * SMS receiver thread.
     */
    private SMSReceiveThread smsReceiver;

    /**
     * SMS check interval in seconds.
     */
    private int checkInterval;

    /**
     * Is modem supporting direct sending.
     */
    private boolean supportDirectSend;

    /**
     * Configurable settings.
     */
    private int configurableSettings;

    /**
     * Lock serial port so only one command is send at the time.
     */
    private final Object baseLock = new Object();

    /**
     * Are messages removed directly after read.
     */
    private boolean autoDelete;

    /**
     * Used memory type to save SMSs.
     */
    private MemoryType memory = MemoryType.UNKNOWN;
    /**
     * SMS messages send.
     */
    private int messagesSent;
    /**
     * SMS messages received.
     */
    private int messagesReceived;

    /**
     * Constructor.
     */
    public GXSMS() {
        phoneNumber = "";
        syncBase = new ReceiveBuffer(getReadBufferSize());
        setConfigurableSettings(AvailableMediaSettings.ALL.getValue());
    }

    /**
     * Constructor.
     *
     * @param port
     *            Serial port.
     * @param baudRateValue
     *            Baud rate.
     * @param dataBitsValue
     *            Data bits.
     * @param parityValue
     *            Parity.
     * @param stopBitsValue
     *            Stop bits.
     */
    public GXSMS(final String port, final BaudRate baudRateValue,
            final int dataBitsValue, final Parity parityValue,
            final StopBits stopBitsValue) {
        phoneNumber = "";
        syncBase = new ReceiveBuffer(getReadBufferSize());
        setConfigurableSettings(AvailableMediaSettings.ALL.getValue());
        setPortName(port);
        setBaudRate(baudRateValue);
        setDataBits(dataBitsValue);
        setParity(parityValue);
        setStopBits(stopBitsValue);
    }

    /**
     * Gets an array of serial port names for the current computer.
     *
     * @return Collection of available serial ports.
     */
    public static String[] getPortNames() {
        return GXSerial.getPortNames();
    }

    /**
     * Get baud rates supported by given serial port.
     *
     * @param portName
     *            Name of serial port.
     * @return Collection of available baud rates.
     */
    public static BaudRate[] getAvailableBaudRates(final String portName) {
        return new BaudRate[] { BaudRate.BAUD_RATE_300, BaudRate.BAUD_RATE_600,
                BaudRate.BAUD_RATE_1800, BaudRate.BAUD_RATE_2400,
                BaudRate.BAUD_RATE_4800, BaudRate.BAUD_RATE_9600,
                BaudRate.BAUD_RATE_19200, BaudRate.BAUD_RATE_38400 };
    }

    /**
     * Get SMS check interval.
     *
     * @return SMS check interval in seconds.
     */
    public final int getSMSCheckInterval() {
        return checkInterval;
    }

    /**
     * Set SMS check interval.
     *
     * @param value
     *            SMS check interval in seconds.
     */
    public final void setSMSCheckInterval(final int value) {
        checkInterval = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final TraceLevel getTrace() {
        return trace;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setTrace(final TraceLevel value) {
        trace = value;
        syncBase.setTrace(value);
    }

    /**
     * Notify clients from error occurred.
     *
     * @param ex
     *            Occurred error.
     */
    final void notifyError(final RuntimeException ex) {
        dispatchError(ex);
    }

    /**
     * Notify clients from new data received.
     *
     * @param e
     *            Received event argument.
     */
    final void notifyReceived(final ReceiveEventArgs e) {
        dispatchReceived(e);
    }

    /**
     * Notify clients from trace events.
     *
     * @param e
     *            Trace event argument.
     */
    final void notifyTrace(final TraceEventArgs e) {
        dispatchTrace(e);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final int getConfigurableSettings() {
        return configurableSettings;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setConfigurableSettings(final int value) {
        configurableSettings = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final boolean properties(final JFrame parent) {
        GXSettings dlg = new GXSettings(parent, true, this);
        dlg.pack();
        dlg.setVisible(true);
        return dlg.isAccepted();
    }

    /**
     * Displays the copyright of the control, user license, and version
     * information, in a dialog box.
     */
    public final void aboutBox() {
        throw new UnsupportedOperationException();
    }

    /**
     * Sends SMS message asynchronously.
     *
     * @param msg
     *            SMS message to send.
     * @see IGXMediaListener#onReceived IGXMediaListener#onReceived
     * @see open open
     * @see close close
     */
    public final void send(final GXSMSMessage msg) {
        send(msg, null);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void send(final Object data, final String target) {
        sendUnchecked(() -> executeWrite(() -> {
            sendTransport(data, target);
            return null;
        }));
    }

    /**
     * Writes one payload on the owning transport worker.
     * @param data outgoing payload
     * @param target optional destination
     */
    private void sendTransport(final Object data, final String target) {
        if (!isOpen()) {
            throw new IllegalStateException(GXMessages.get("MediaClosed"));
        }
        if (data instanceof GXSMSMessage) {
            GXSMSMessage msg = (GXSMSMessage) data;
            synchronized (baseLock) {
                if (trace == TraceLevel.VERBOSE) {
                    notifyTrace(new TraceEventArgs(TraceTypes.SENT,
                            msg.getPhoneNumber() + " : " + msg.getData()));
                }
                // Reset last position.
                synchronized (syncBase.getSync()) {
                    syncBase.resetLastPosition();
                }
                // Use default phone number if new is not set.
                String number = phoneNumber;
                if (msg.getPhoneNumber() != null
                        && !msg.getPhoneNumber().equals("")) {
                    number = msg.getPhoneNumber();
                }
                if (number == null || number.equals("")) {
                    throw new IllegalArgumentException(GXMessages.get("InvalidPhoneNumber"));
                }
                sendMessage(msg.getData(), number, msg.getCodeType());
            }
        } else if (data instanceof String) {
            GXSMSMessage msg = new GXSMSMessage();
            msg.setData(data.toString());
            msg.setPhoneNumber(target);
            sendTransport(msg, null);
        } else {
            throw new IllegalArgumentException(GXMessages.get("InvalidData"));
        }
    }

    /**
     * Get error from the string.
     *
     * @param reply
     *            Reply string from the modem.
     * @return Error string if exists.
     */
    private static String getError(final String reply) {

        int pos = reply.indexOf(GXSMSPdu.ERROR);
        if (pos != -1) {
            return reply.substring(pos + GXSMSPdu.ERROR.length()).trim();
        }
        return reply.trim();
    }

    /*
     * Open serial port and call to phone number.
     */

    /**
     * Acquires the transport on the lifecycle worker and publishes readiness.
     * @throws Exception if configuration or connection acquisition fails
     */
    @Override
    protected final void openTransport() throws Exception {
        closeTransport();
        syncBase = new ReceiveBuffer(getReadBufferSize());
        syncBase.open();
        syncBase.setTrace(trace);
        try {
            if (getPortName() == null || getPortName().isEmpty()) {
                throw new IllegalArgumentException(
                        GXMessages.get("PortNotSelected"));
            }
            synchronized (syncBase.getSync()) {
                syncBase.resetLastPosition();
            }
            notifyMediaStateChange(MediaState.OPENING);
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException();
            }
            if (trace.ordinal() >= TraceLevel.INFO.ordinal()) {
                notifyTrace(new TraceEventArgs(TraceTypes.INFO,
                        "Settings: Port: " + this.getPortName() + " Baud Rate: "
                                + getBaudRate() + " Data Bits: "
                                + (new Integer(getDataBits())).toString()
                                + " Parity: " + getParity().toString()
                                + " Stop Bits: " + getStopBits().toString()));
            }
            transport.open();
            // CHECKSTYLE:OFF
            Thread.sleep(100);
            // CHECKSTYLE:ON
            try {
                // Send AT
                synchronized (baseLock) {
                    if (getInitializeCommands() != null) {
                        for (String it : getInitializeCommands()) {
                            sendCommand(it + "\r\n", true);
                        }
                    }
                    String reply;
                    // Send AT
                    reply = sendCommand("AT\r", false);
                    if (reply.compareToIgnoreCase("OK") != 0) {
                        reply = sendCommand("AT\r", false);
                        if (reply.compareToIgnoreCase("OK") != 0) {
                            reply = sendCommand("+++", "+++", true);
                            if (reply.equals("")) {
                                throw new RuntimeException(GXMessages.get("InvalidReply"));
                            }
                            reply = sendCommand("AT\r", true);
                            if (reply.compareToIgnoreCase("OK") != 0) {
                                throw new RuntimeException(GXMessages.get("InvalidReply"));
                            }
                        }
                    }
                    // Enable error reporting. It's OK if this fails.
                    sendCommand("AT+CMEE\r", false);
                    // Enable verbode error code,
                    reply = sendCommand("AT+CMEE=2\r", false);
                    if (!reply.equals("OK")) {
                        // Enable numeric error codes
                        sendCommand("AT+CMEE=1\r", false);
                    }
                    reply = sendCommand("AT+CPIN=?\r", false);
                    boolean pinSupported = reply.equals("OK");
                    // Is PIN Code supported.
                    if (pinSupported) {
                        // Check PIN-Code
                        reply = sendCommand("AT+CPIN?\r", false);
                        if (reply.contains("ERROR:")) {
                            throw new RuntimeException(
                                    GXMessages.get("PinReadFailed", getError(reply)));
                        }
                        // If PIN code is needed.
                        if (!reply.equals("+CPIN: READY")) {
                            if (pin == null || pin.equals("")) {
                                throw new RuntimeException(GXMessages.get("PinRequired"));
                            }
                            reply = sendCommand(
                                    String.format("AT+CPIN=\"%1$s\"\r", pin),
                                    false);
                            if (!reply.equals("OK")) {
                                throw new RuntimeException(
                                        GXMessages.get("PinSetFailed", getError(reply)));
                            }
                            // Ask PIN Code again.
                            reply = sendCommand("AT+CPIN?\r", false);
                            if (!reply.equals("OK")) {
                                throw new RuntimeException(
                                        GXMessages.get("PinSetFailed", getError(reply)));
                            }
                        }
                    }
                    // Is direct SMS sending supported.
                    reply = sendCommand("at+cmgs=?\r", false);
                    supportDirectSend = reply.contains("OK");
                    // Start SMS checker.
                    if (checkInterval != 0) {
                        smsReceiver = new SMSReceiveThread(this);
                        smsReceiver.start();
                    }
                }
            } catch (RuntimeException ex) {
                closeTransport();
                throw ex;
            }
            notifyMediaStateChange(MediaState.OPEN);
        } catch (Exception ex) {
            closeTransport();
            throw ex;
        }
    }

    /**
     * Write bytes to the serial port.
     *
     * @param value
     *            Bytes to send.
     */
    private void writeSerial(final byte[] value) {
        try {
            transport.send(value, null);
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new java.util.concurrent.CompletionException(ex);
        }
    }

    /** Sends a modem command and updates protocol counters. */
    private void sendBytes(final byte[] value) {
        synchronized (baseLock) {
            if (trace == TraceLevel.VERBOSE) {
                notifyTrace(new TraceEventArgs(TraceTypes.SENT, value));
            }
            // Reset last position if Eop is used.
            synchronized (syncBase.getSync()) {
                syncBase.resetLastPosition();
            }
            writeSerial(value);
            addBytesSent(value.length);
        }
    }

    /**
     * Send command to the serial port.
     *
     * @param cmd
     *            Command to send.
     * @param throwError
     *            Is error thrown if there is no reply.
     * @return Received reply from the modem.
     */
    private String sendCommand(final String cmd, final boolean throwError) {
        return sendCommand(cmd, null, throwError);
    }

    /**
     * Send command to the serial port.
     *
     * @param cmd
     *            Command to send.
     * @param eop
     *            End of packet if used.
     * @param throwError
     *            Is error thrown if there is no reply.
     * @return Received reply from the modem.
     */
    private String sendCommand(final String cmd, final String eop,
            final boolean throwError) {
        final int expectedMinimumByteCount = 5;
        ReceiveParameters<String> p =
                new ReceiveParameters<String>(String.class);
        p.setWaitTime(commadWaitTime);
        if (eop != null) {
            p.setEop(eop);
        } else {
            p.setEop("\r\n");
        }

        if (p.getEop().equals("")) {
            p.setEop(null);
            p.setCount(cmd.length());
        }
        try {
            sendBytes(cmd.getBytes("ASCII"));
        } catch (UnsupportedEncodingException ex) {
            throw new RuntimeException(ex.getMessage());
        }
        StringBuilder sb = new StringBuilder();
        int index = -1;
        String reply = "";
        while (index == -1) {
            if (!receive(p)) {
                if (throwError) {
                    throw new RuntimeException(
                            GXMessages.get("ModemNoAnswer"));
                }
                return "";
            }
            sb.append(p.getReply());
            reply = sb.toString();
            // Remove echo.
            if (sb.length() >= cmd.length() && reply.startsWith(cmd)) {
                sb.delete(0, cmd.length());
                reply = sb.toString();
                // Remove echo and return if we are not expecting reply.
                if (eop != null && eop.equals("")) {
                    return "";
                }
            }
            if (eop != null) {
                index = reply.lastIndexOf(eop);
            } else if (reply.length() > expectedMinimumByteCount) {
                index = reply.lastIndexOf("\r\nOK\r\n");
                if (index == -1) {
                    index = reply.lastIndexOf("ERROR:");
                } else if (index != 0) {
                    // If there is a message before OK show it.
                    reply = reply.substring(0, index);
                    index = 0;
                }
            }
            p.setReply(null);
        }
        if (index != 0 & eop == null) {
            reply = reply.substring(0, 0) + reply.substring(0 + index);
        }
        reply = reply.trim();
        return reply;
    }

    /** Releases transport resources, including a partially acquired connection. */
    @Override
    protected final void closeTransport() {
        syncBase.close();
        SMSReceiveThread poller = smsReceiver;
        smsReceiver = null;
        if (poller != null) {
            poller.interrupt();
        }
        boolean wasOpen = transport.isOpen();
        try {
            if (wasOpen) {
                notifyMediaStateChange(MediaState.CLOSING);
            }
        } finally {
            try {
                transport.close();
            } finally {
                awaitReceiver(poller);
                if (wasOpen) {
                    resetBytesSent();
                    notifyMediaStateChange(MediaState.CLOSED);
                }
            }
        }
    }

    /**
     * Used baud rate for communication. Can be changed without disconnecting.
     *
     * @return Used baud rate.
     */
    public final BaudRate getBaudRate() {
        return transport.getBaudRate();
    }

    /**
     * Set new baud rate.
     *
     * @param value
     *            New baud rate.
     */
    public final void setBaudRate(final BaudRate value) {
        boolean change = getBaudRate() != value;
        if (change) {
            transport.setBaudRate(value);
            notifyPropertyChanged("BaudRate");
        }
    }

    /**
     * Gets the phone number.
     *
     * @return Phone number.
     */
    public final String getPhoneNumber() {
        return phoneNumber;
    }

    /**
     * Sets the phone number.
     *
     * @param value
     *            Phone number.
     */
    public final void setPhoneNumber(final String value) {
        boolean change =
                phoneNumber == null || phoneNumber.equalsIgnoreCase(value);
        phoneNumber = value;
        if (change) {
            notifyPropertyChanged("BaudRate");
        }
    }

    /**
     * Get PIN Code.
     *
     * @return PIN Code.
     */
    public final String getPINCode() {
        return pin;
    }

    /**
     * Set PIN Code.
     *
     * @param value
     *            PIN Code.
     */
    public final void setPINCode(final String value) {
        pin = value;
    }

    /**
     * Gets how long (milliseconds) modem answer is waited when connection is
     * made.
     *
     * @return Wait time in milliseconds.
     */
    public final int getConnectionWaitTime() {
        return connectionWaitTime;
    }

    /**
     * Sets how long (milliseconds) modem answer is waited when connection is
     * made.
     *
     * @param value
     *            Wait time in milliseconds.
     */
    public final void setConnectionWaitTime(final int value) {
        boolean change = connectionWaitTime != value;
        connectionWaitTime = value;
        if (change) {
            notifyPropertyChanged("ConnectionWaitTime");
        }
    }

    /**
     * Gets how long (milliseconds) modem answer is waited when command is send
     * for the modem.
     *
     * @return Wait time in milliseconds.
     */
    public final int getCommandWaitTime() {
        return commadWaitTime;
    }

    /**
     * Sets how long (milliseconds) modem answer is waited when command is send
     * for the modem.
     *
     * @param value
     *            Wait time in milliseconds.
     */
    public final void setCommandWaitTime(final int value) {
        boolean change = commadWaitTime != value;
        commadWaitTime = value;
        if (change) {
            notifyPropertyChanged("CommadWaitTime");
        }
    }

    /**
     * Get break state.
     *
     * @return True if the port is in a break state; otherwise, false.
     */
    public final boolean isBreakState() {
        return transport.getBreakState();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isBreakState()}
     * @deprecated Use {@link #isBreakState()} instead.
     */
    @Deprecated
    public final boolean getBreakState() {
        return isBreakState();
    }

    /**
     * Set break state.
     *
     * @param value
     *            True if the port is in a break state; otherwise, false.
     */
    public final void setBreakState(final boolean value) {
        boolean change;
        change = isBreakState() != value;
        if (change) {
            transport.setBreakState(value);
            notifyPropertyChanged("BreakState");
        }
    }

    /**
     * Gets the number of bytes in the receive buffer.
     *
     * @return Amount of read bytes.
     */
    public final int getBytesToRead() {
        return transport.getBytesToRead();
    }

    /**
     * Gets the number of bytes in the send buffer.
     *
     * @return Amount of bytes to write in the send buffer.
     */
    public final int getBytesToWrite() {
        return transport.getBytesToWrite();
    }

    /**
     * Gets the state of the Carrier Detect line for the port.
     *
     * @return Is Carrier Detect in holding state.
     */
    public final boolean isCdHolding() {
        return transport.getCDHolding();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isCdHolding()}
     * @deprecated Use {@link #isCdHolding()} instead.
     */
    @Deprecated
    public final boolean getCDHolding() {
        return isCdHolding();
    }

    /**
     * Gets the state of the Clear-to-Send line.
     *
     * @return Clear-to-Send state.
     */
    public final boolean isCtsHolding() {
        return transport.getCtsHolding();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isCtsHolding()}
     * @deprecated Use {@link #isCtsHolding()} instead.
     */
    @Deprecated
    public final boolean getCtsHolding() {
        return isCtsHolding();
    }

    /**
     * Gets the standard length of data bits per byte.
     *
     * @return Amount of data bits.
     */
    public final int getDataBits() {
        return transport.getDataBits();
    }

    /**
     * Sets the standard length of data bits per byte.
     *
     * @param value
     *            Amount of data bits.
     */
    public final void setDataBits(final int value) {
        boolean change;
        change = getDataBits() != value;
        if (change) {
            transport.setDataBits(value);
            notifyPropertyChanged("DataBits");
        }
    }

    /**
     * Gets the state of the Data Set Ready (DSR) signal.
     *
     * @return Is Data Set Ready set.
     */
    public final boolean isDsrHolding() {
        return transport.getDsrHolding();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isDsrHolding()}
     * @deprecated Use {@link #isDsrHolding()} instead.
     */
    @Deprecated
    public final boolean getDsrHolding() {
        return isDsrHolding();
    }

    /**
     * Get is Data Terminal Ready (DTR) signal enabled.
     *
     * @return Is DTR enabled.
     */
    public final boolean isDtrEnable() {
        return transport.getDtrEnable();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isDtrEnable()}
     * @deprecated Use {@link #isDtrEnable()} instead.
     */
    @Deprecated
    public final boolean getDtrEnable() {
        return isDtrEnable();
    }

    /**
     * Set is Data Terminal Ready (DTR) signal enabled.
     *
     * @param value
     *            Is DTR enabled.
     */
    public final void setDtrEnable(final boolean value) {
        boolean change;
        change = isDtrEnable() != value;
        transport.setDtrEnable(value);
        if (change) {
            notifyPropertyChanged("DtrEnable");
        }
    }

    /**
     * Gets the handshaking protocol for serial port transmission of data.
     *
     * @return Used handshake protocol.
     */
    public final Handshake getHandshake() {
        return transport.getHandshake();
    }

    /**
     * Sets the handshaking protocol for serial port transmission of data.
     *
     * @param value
     *            Handshake protocol.
     */
    public final void setHandshake(final Handshake value) {
        boolean change;
        change = getHandshake() != value;
        if (change) {
            transport.setHandshake(value);
            notifyPropertyChanged("Handshake");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final boolean isOpen() {
        return transport.isOpen();
    }

    /**
     * Gets the parity-checking protocol.
     *
     * @return Used parity.
     */
    public final Parity getParity() {
        return transport.getParity();
    }

    /**
     * Sets the parity-checking protocol.
     *
     * @param value
     *            Used parity.
     */
    public final void setParity(final Parity value) {
        boolean change;
        change = getParity() != value;
        if (change) {
            transport.setParity(value);
            notifyPropertyChanged("Parity");
        }
    }

    /**
     * Gets the port for communications, including but not limited to all
     * available COM ports.
     *
     * @return Used serial port
     */
    public final String getPortName() {
        return transport.getPortName();
    }

    /**
     * Sets the port for communications, including but not limited to all
     * available COM ports.
     *
     * @param value
     *            Used serial port.
     */
    public final void setPortName(final String value) {
        boolean change;
        change = !value.equals(getPortName());
        transport.setPortName(value);
        if (change) {
            notifyPropertyChanged("PortName");
        }
    }

    /**
     * Gets the size of the serial port input buffer.
     *
     * @return Size of input buffer.
     */
    public final int getReadBufferSize() {
        return transport.getReadBufferSize();
    }

    /**
     * Sets the size of the serial port input buffer.
     *
     * @param value
     *            Size of input buffer.
     */
    public final void setReadBufferSize(final int value) {
        boolean change;
        change = getReadBufferSize() != value;
        if (change) {
            transport.setReadBufferSize(value);
            notifyPropertyChanged("ReadBufferSize");
        }
    }

    /**
     * Gets the number of milliseconds before a time-out occurs when a read
     * operation does not finish.
     *
     * @return Read timeout.
     */
    public final int getReadTimeout() {
        return transport.getReadTimeout();
    }

    /**
     * Sets the number of milliseconds before a time-out occurs when a read
     * operation does not finish.
     *
     * @param value
     *            Read timeout.
     */
    public final void setReadTimeout(final int value) {
        boolean change = transport.getReadTimeout() != value;
        transport.setReadTimeout(value);
        if (change) {
            notifyPropertyChanged("ReadTimeout");
        }
    }

    /**
     * Gets a value indicating whether the Request to Send (RTS) signal is
     * enabled during serial communication.
     *
     * @return Is RTS enabled.
     */
    public final boolean isRtsEnable() {
        return transport.getRtsEnable();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isRtsEnable()}
     * @deprecated Use {@link #isRtsEnable()} instead.
     */
    @Deprecated
    public final boolean getRtsEnable() {
        return isRtsEnable();
    }

    /**
     * Sets a value indicating whether the Request to Send (RTS) signal is
     * enabled during serial communication.
     *
     * @param value
     *            Is RTS enabled.
     */
    public final void setRtsEnable(final boolean value) {
        boolean change;
        change = isRtsEnable() != value;
        transport.setRtsEnable(value);
        if (change) {
            notifyPropertyChanged("RtsEnable");
        }
    }

    /**
     * Gets the standard number of stop bits per byte.
     *
     * @return Used stop bits.
     */
    public final StopBits getStopBits() {
        return transport.getStopBits();
    }

    /**
     * Sets the standard number of stop bits per byte.
     *
     * @param value
     *            Used stop bits.
     */
    public final void setStopBits(final StopBits value) {
        boolean change;
        change = getStopBits() != value;
        if (change) {
            transport.setStopBits(value);
            notifyPropertyChanged("StopBits");
        }
    }

    /**
     * Gets the number of milliseconds before a time-out occurs when a write
     * operation does not finish.
     *
     * @return Used time out.
     */
    public final int getWriteTimeout() {
        return transport.getWriteTimeout();
    }

    /**
     * Sets the number of milliseconds before a time-out occurs when a write
     * operation does not finish.
     *
     * @param value
     *            Used time out.
     */
    public final void setWriteTimeout(final int value) {
        boolean change = transport.getWriteTimeout() != value;
        if (change) {
            transport.setWriteTimeout(value);
            notifyPropertyChanged("WriteTimeout");
        }
    }

    /**
     * Send message.
     *
     * @param message
     *            Message to send.
     * @param target
     *            Receiver.
     * @param type
     *            Message code type.
     */
    void sendMessage(final String message, final String target,
            final MessageCodeType type) {
        String receiver2 = target;
        if (receiver2 == null || receiver2.isEmpty()) {
            throw new IllegalArgumentException(GXMessages.get("InvalidReceiver"));
        }
        // Remove spaces.
        receiver2 = receiver2.replace(" ", "").replace("-", "").replace("(", "")
                .replace(")", "").trim();
        // Send EOF
        // CHECKSTYLE:OFF
        sendBytes(new byte[] { 26 });
        // CHECKSTYLE:ON
        // Code PDU.
        String data = GXSMSPdu.code(receiver2, message, type);
        long len = (data.length() / 2) - 1;
        String cmd;
        // Save SMS before send.
        if (!supportDirectSend) {
            cmd = String.format("AT+CMGW=%1$s\r", len);
        } else {
            cmd = String.format("AT+CMGS=%1$s\r", len);
        }
        // CHECKSTYLE:OFF
        String reply =
                sendCommand(cmd, new String(new char[] { (char) 0x20 }), false);
        // CHECKSTYLE:ON
        if (!reply.equals(">")) {
            throw new RuntimeException(GXMessages.get("SmsSendFailed"));
        }
        reply = sendCommand(data, "", false);
        // CHECKSTYLE:OFF
        reply = sendCommand(new String(new char[] { 26 }), false);
        // CHECKSTYLE:ON
        if (!reply.startsWith("+CMGW:")) {
            throw new RuntimeException(
                    GXMessages.get("SmsSendFailedDetails", getError(reply)));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getSettings() {
        StringBuilder sb = new StringBuilder();
        String nl = System.getProperty("line.separator");
        if (pin != null && !pin.isEmpty()) {
            sb.append("<PIN>");
            sb.append(pin);
            sb.append("</PIN>");
            sb.append(nl);
        }
        if (phoneNumber != null && !phoneNumber.isEmpty()) {
            sb.append("<Number>");
            sb.append(phoneNumber);
            sb.append("</Number>");
            sb.append(nl);
        }
        if (checkInterval != 0) {
            sb.append("<Interval>");
            sb.append(checkInterval);
            sb.append("</Interval>");
            sb.append(nl);
        }
        sb.append(transport.getSettings());
        if (initializeCommands != null && initializeCommands.length != 0) {
            sb.append("<Init>");
            for (String it : initializeCommands) {
                sb.append(it);
                sb.append(';');
            }
            // Remove last ;
            sb.setLength(sb.length() - 1);
            sb.append("</Init>");
            sb.append(nl);
        }
        return sb.toString();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setSettings(final String value) {
        // Reset to default values.
        phoneNumber = "";
        pin = "";
        checkInterval = 0;
        transport.setSettings("");
        initializeCommands = new String[0];

        if (value != null && !value.isEmpty()) {
            try {
                DocumentBuilderFactory factory =
                        DocumentBuilderFactory.newInstance();
                DocumentBuilder builder = factory.newDocumentBuilder();
                StringBuilder sb = new StringBuilder();
                if (value.startsWith("<?xml version=\"1.0\"?>")) {
                    sb.append(value);
                } else {
                    String nl = System.getProperty("line.separator");
                    sb.append("<?xml version=\"1.0\"?>\r\n");
                    sb.append(nl);
                    sb.append("<Net>");
                    sb.append(value);
                    sb.append(nl);
                    sb.append("</Net>");
                }
                InputSource is =
                        new InputSource(new StringReader(sb.toString()));
                Document doc = builder.parse(is);
                doc.getDocumentElement().normalize();
                NodeList nList = doc.getChildNodes();
                if (nList.getLength() != 1) {
                    throw new IllegalArgumentException(
                            GXMessages.get("InvalidXmlRoot"));
                }
                nList = nList.item(0).getChildNodes();
                for (int pos = 0; pos < nList.getLength(); ++pos) {
                    Node it = nList.item(pos);
                    if (it.getNodeType() == Node.ELEMENT_NODE) {
                        if ("Port".equalsIgnoreCase(it.getNodeName())) {
                            setPortName(it.getFirstChild().getNodeValue());
                        } else if ("BaudRate"
                                .equalsIgnoreCase(it.getNodeName())) {
                            setBaudRate(BaudRate.forValue(Integer.parseInt(
                                    it.getFirstChild().getNodeValue())));
                        } else if ("StopBits"
                                .equalsIgnoreCase(it.getNodeName())) {
                            setStopBits(StopBits.values()[Integer.parseInt(
                                    it.getFirstChild().getNodeValue())]);
                        } else if ("Parity"
                                .equalsIgnoreCase(it.getNodeName())) {
                            setParity(Parity.values()[Integer.parseInt(
                                    it.getFirstChild().getNodeValue())]);
                        } else if ("DataBits"
                                .equalsIgnoreCase(it.getNodeName())) {
                            setDataBits(Integer.parseInt(
                                    it.getFirstChild().getNodeValue()));
                        } else if ("Number"
                                .equalsIgnoreCase(it.getNodeName())) {
                            setPhoneNumber(it.getFirstChild().getNodeValue());
                        } else if ("PIN".equalsIgnoreCase(it.getNodeName())) {
                            setPINCode(it.getFirstChild().getNodeValue());
                        } else if ("Interval"
                                .equalsIgnoreCase(it.getNodeName())) {
                            setSMSCheckInterval(Integer.parseInt(
                                    it.getFirstChild().getNodeValue()));
                        } else if ("Init".equalsIgnoreCase(it.getNodeName())) {
                            initializeCommands = it.getFirstChild()
                                    .getNodeValue().split("[;]");
                        }
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void copy(final Object target) {
        GXSMS tmp = (GXSMS) target;
        setPortName(tmp.getPortName());
        setBaudRate(tmp.getBaudRate());
        setStopBits(tmp.getStopBits());
        setParity(tmp.getParity());
        setDataBits(tmp.getDataBits());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getName() {
        return getPortName();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getMediaType() {
        return "SMS";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void validate() {
        if (getPortName() == null || getPortName().length() == 0) {
            throw new RuntimeException(GXMessages.get("InvalidPortName"));
        }
    }

    /**
     * Get modem initial settings.
     *
     * @return Initialize commands.
     */
    public final String[] getInitializeCommands() {
        return initializeCommands;
    }

    /**
     * Set modem initial settings.
     *
     * @param value
     *            Initialize commands.
     */
    public final void setInitializeCommands(final String[] value) {
        initializeCommands = value;
    }

    /**
     * End of packet is not used with SMS.
     *
     * @return End of packet is not used with SMS.
     */
    @Override
    public final Object getEop() {
        return null;
    }

    /**
     * End of packet is not used with SMS.
     *
     * @param value value
     */
    @Override
    public final void setEop(final Object value) {
    }

    /**
     * Test is modem available.
     *
     * @return True, if modem is working.
     */
    public final boolean test() {
        try {
            if (sendCommand("AT\r", false).equalsIgnoreCase("OK")) {
                return true;
            }
            return false;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /**
     * Gets are messages removed after read from the SIM or phone memory.
     * Default is false.
     *
     * @return Is auto delete used.
     */
    public final boolean isAutoDelete() {
        return autoDelete;
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isAutoDelete()}
     * @deprecated Use {@link #isAutoDelete()} instead.
     */
    @Deprecated
    public final boolean getAutoDelete() {
        return isAutoDelete();
    }

    /**
     * Sets are messages removed after read from the SIM or phone memory.
     * Default is false.
     *
     * @param value
     *            Is auto delete used.
     */
    public final void setAutoDelete(final boolean value) {
        autoDelete = value;
    }

    /**
     * Get used memory type. Default value is MemoryType.SIM.
     *
     * @return Used memory type.
     */
    public final MemoryType getMemory() {
        return memory;
    }

    /**
     * Sets used memory type.
     *
     * @param value
     *            Used memory type.
     */
    public final void setMemory(final MemoryType value) {
        memory = value;
    }

    /**
     * Delete message from give index.
     *
     * @param index
     *            Index where message is removed.
     * @return Delete command to send to the modem.
     */
    private String deleteMessage(final int index) {
        String reply =
                sendCommand(String.format("AT+CMGD=%1$s\r", index), false);
        return reply;
    }

    /**
     * Delete SMS from the selected index.
     *
     * @param index
     *            Index where message is removed.
     */
    public final void delete(final int index) {
        String reply = deleteMessage(index);
        if (!reply.equals("OK")) {
            throw new RuntimeException(GXMessages.get("SmsDeleteFailed", index, reply));
        }
    }

    /**
     * Delete ALL SMS from the phone.
     */
    public final void deleteAll() {
        GXSMSMemoryInfo info = getMemoryCapacity();
        // If there are no messages to remove.
        if (info.getCount() == 0) {
            return;
        }
        synchronized (baseLock) {
            for (int pos = 1; pos != info.getMaximum() + 1; ++pos) {
                String reply = deleteMessage(pos);
                if (!reply.equals("OK")) {
                    throw new RuntimeException(GXMessages.get("SmsDeleteFailed", pos, reply));
                }
            }
        }
    }

    /**
     * Read all messages from the selected memory.
     *
     * @return Collection of SMS messages from the device.
     */
    public final GXSMSMessage[] read() {
        final String expectedReply = "+CMGR:";
        GXSMSMemoryInfo info = getMemoryCapacity();
        // If there are no messages to read.
        if (info.getCount() == 0) {
            return new GXSMSMessage[0];
        }
        java.util.ArrayList<GXSMSMessage> messages =
                new java.util.ArrayList<GXSMSMessage>();
        synchronized (baseLock) {
            for (int pos = 1; pos != info.getMaximum() + 1; ++pos) {
                String reply = sendCommand(String.format("AT+CMGR=%1$s\r", pos),
                        false);
                if (reply.startsWith(expectedReply)) {
                    reply = reply.substring(0, 0)
                            + reply.substring(0 + expectedReply.length());
                    String[] tmp = reply.split("[,]", -1);
                    GXSMSMessage msg = new GXSMSMessage();
                    msg.setIndex(pos);
                    String status = tmp[0].replace("\"", "").trim();
                    if (status.startsWith("STO")) {
                        if (status.contains("UNSENT")) {
                            msg.setStatus(MessageStatus.NOT_SENT);
                        } else if (status.contains("UNREAD")) {
                            msg.setStatus(MessageStatus.NOT_READ);
                        } else if (status.contains("Read")) {
                            msg.setStatus(MessageStatus.READ);
                        } else if (status.contains("Sent")) {
                            msg.setStatus(MessageStatus.SENT);
                        }
                    } else {
                        msg.setStatus(MessageStatus
                                .forValue(Integer.parseInt(status)));
                    }
                    // If this is not a empty message
                    if (tmp.length != 1) {
                        String[] m = tmp[2].split("\r\n");
                        if (m.length != 2) {
                            continue;
                        }
                        GXSMSPdu.encode(m[1], msg);
                        // If this message is not read yet.
                        if (msg.getStatus() == MessageStatus.NOT_READ
                                && msg.getPhoneNumber().equals("")) {
                            continue;
                        }
                    }
                    messages.add(msg);
                    // If all messages are read.
                    if (messages.size() == info.getCount()) {
                        break;
                    }
                }
            }
        }
        return messages.toArray(new GXSMSMessage[0]);
    }

    /**
     * Returns used and maximum SMS capacity.
     *
     * @return SMS memory info class where information is filled.
     */
    public final GXSMSMemoryInfo getMemoryCapacity() {
        final int expectedArraySize = 9;
        synchronized (baseLock) {
            String reply = sendCommand("AT+CPMS?\r", false);
            // for read/delete", "for write/send" , "for receive
            // "SM": SIM message store
            // "ME": ME message store
            // "MT": any of the storages associated with ME
            if (reply.startsWith("ERROR:")) {
                return null;
            }
            int ret = reply.lastIndexOf("\"SM\",");
            if (ret == -1) {
                throw new RuntimeException(GXMessages.get("SmsCapacityFailed"));
            }
            String[] results = reply.split(",");
            if (results.length != expectedArraySize) {
                throw new RuntimeException(GXMessages.get("SmsCapacityFailed"));
            }
            GXSMSMemoryInfo info = new GXSMSMemoryInfo();
            info.setCount(Integer.parseInt(results[1]));
            info.setMaximum(Integer.parseInt(results[2]));
            return info;
        }
    }

    /**
     * Returns network state.
     *
     * @return Network state.
     */
    public final NetworkState getNetworkState() {
        synchronized (baseLock) {
            String reply = sendCommand("AT+CREG=?\r", false);
            if (reply.startsWith("ERROR")) {
                return NetworkState.DENIED;
            }
            reply = sendCommand("AT+CREG?\r", false);
            if (reply.startsWith("ERROR:")) {
                throw new RuntimeException(
                        GXMessages.get("NetworkStateFailedDetails", getError(reply)));
            }

            int ret = reply.lastIndexOf("+CREG:");
            if (ret == -1) {
                throw new RuntimeException(GXMessages.get("NetworkStateFailed"));
            }
            String[] results = reply.split(",|:");
            // CHECKSTYLE:OFF
            if (results.length != 3) {
                throw new RuntimeException(GXMessages.get("SignalQualityFailed"));
            }
            // CHECKSTYLE:ON
            return NetworkState.forValue(Integer.parseInt(results[2]));
        }
    }

    /**
     * Returns received signal strength indication (RSSI) and channel bit error
     * rate (BER).
     *
     * @return Signal quality information.
     */
    public final GXSMSSignalQualityInfo getSignalQuality() {
        final int expectedArraySize = 3;
        GXSMSSignalQualityInfo info = new GXSMSSignalQualityInfo();
        synchronized (baseLock) {
            // If modem don't support this.
            String reply = sendCommand("AT+CSQ=?\r", false);
            if (reply.startsWith("ERROR")) {
                return info;
            }
            reply = sendCommand("AT+CSQ\r", false);
            if (reply.contains("ERROR:")) {
                throw new RuntimeException(
                        GXMessages.get("SignalQualityFailedDetails", getError(reply)));
            }

            int ret = reply.lastIndexOf("CSQ:");
            if (ret == -1) {
                throw new RuntimeException(GXMessages.get("SignalQualityFailed"));
            }
            String[] results = reply.split(",|:");
            if (results.length != expectedArraySize) {
                throw new RuntimeException(GXMessages.get("SignalQualityFailed"));
            }
            info.setRssi(Integer.parseInt(results[1].trim()));
            info.setBer(Integer.parseInt(results[2].trim()));
            return info;
        }
    }

    /**
     * Returns battery charge level and average power consumption.
     *
     * @return Info class where battery capacity and average power consumption
     *         are filled. Null is returned if
     */
    public final GXSMSBatteryInfo getBatteryCharge() {
        final int expectedArraySize = 4;
        GXSMSBatteryInfo info = new GXSMSBatteryInfo();
        synchronized (baseLock) {
            // If modem don't support this.
            String reply = sendCommand("AT^SBC=?\r", false);
            if (reply.startsWith("ERROR")) {
                return info;
            }
            reply = sendCommand("AT^SBC?\r", false);
            if (reply.equals("")) {
                throw new RuntimeException(GXMessages.get("BatteryChargeFailed"));
            }

            int ret = reply.lastIndexOf("SBC:");
            if (ret == -1) {
                throw new RuntimeException(GXMessages.get("BatteryChargeFailed"));
            }
            String[] results = reply.split(",|:");
            if (results.length != expectedArraySize) {
                throw new RuntimeException(GXMessages.get("BatteryChargeFailed"));
            }
            // CHECKSTYLE:OFF
            info.setBatteryCapacity(Integer.parseInt(results[2]));
            info.setAveragePowerConsumption(Integer.parseInt(results[3]));
            // CHECKSTYLE:ON
        }
        return info;
    }

    /**
     * Return all available information from the modem.
     *
     * @return String array of modem settings.
     */
    public final String[] getInfo() {
        final int expectedMinimumSize = 5;
        java.util.ArrayList<String> info = new java.util.ArrayList<String>();
        synchronized (baseLock) {
            // Get manufacturer.
            String reply = sendCommand("AT+CGMI\r", false);
            if (!reply.startsWith("ERROR:")) {
                info.add("Manufacturer: " + reply);
            } else {
                info.add("Manufacturer: Unknown");
            }
            // Get Model.
            reply = sendCommand("AT+CGMM\r", false);
            if (!reply.startsWith("ERROR:")) {
                info.add("Model: " + reply);
            } else {
                info.add("Model: Unknown");
            }
            // Get supported features.
            reply = sendCommand("AT+GCAP\r", false);
            if (!reply.startsWith("ERROR:")) {
                info.add("Features: " + reply);
            }
            // Serial port speed.
            reply = sendCommand("AT+IPR?\r", false);
            int pos = reply.indexOf("+IPR:");
            if (pos != -1) {
                info.add("Serial port speed: "
                        + reply.substring(pos + expectedMinimumSize));
            }
        }
        return info.toArray(new String[info.size()]);
    }

    /**
     * Get amount of sent messages.
     *
     * @return Amount of sent messages.
     */
    public final int getMessagesSent() {
        return messagesSent;
    }

    /**
     * Set amount of messages sent.
     *
     * @param value
     *            Amount of sent messages.
     */
    final void setMessagesSent(final int value) {
        messagesSent = value;
    }

    /**
     * Gets amount of received messages.
     *
     * @return Amount of received messages.
     */
    public final int getMessagesReceived() {
        return messagesReceived;
    }

    /**
     * Sets amount of received messages.
     *
     * @param value
     *            Amount of received messages.
     */
    private void setMessagesReceived(final int value) {
        messagesReceived = value;
    }

    /**
     * Resets sent and received message counters.
     */
    public final void resetMessageCounters() {
        setMessagesReceived(0);
        setMessagesSent(0);
    }

    /**
     * Sends an SMS by decoding UTF-8 bytes, matching the C# media contract.
     * @param data UTF-8 message text; captured before queuing the operation
     * @param receiver destination phone number, or null to use the configured number
     * @return future completing with null after modem acceptance, or exceptionally
     * if the media is closed, the receiver is invalid or the modem rejects sending
     * @throws NullPointerException if data is null
     */
    @Override
    public final CompletableFuture<Void> sendAsync(final byte[] data, final String receiver) {
        final GXSMSMessage message = new GXSMSMessage();
        message.setData(new String(data, java.nio.charset.StandardCharsets.UTF_8));
        message.setPhoneNumber(receiver);
        return executeWrite(() -> {
            sendTransport(message, null);
            return null;
        });
    }

    /**
     * Serializes modem commands with sends. A closed connection fails before modem access.
     * @param <T> modem response type
     * @param command blocking modem operation
     * @return cancellable future carrying the response or the command failure
     */
    private <T> CompletableFuture<T> modemAsync(final java.util.concurrent.Callable<T> command) {
        return executeWrite(() -> {
            if (!isOpen()) {
                throw new IllegalStateException(GXMessages.get("MediaClosed"));
            }
            return command.call();
        });
    }

    /**
     * Queues {@link #read()} on the media worker.
     * Cancelling queued work prevents execution. Interrupting active work closes
     * the connection and cannot undo commands already accepted by the modem.
     * @return future completing with messages held in the selected storage,
     * or exceptionally if closed, rejected or the modem command fails
     */
    public final CompletableFuture<GXSMSMessage[]> readAsync() {
        return modemAsync(this::read);
    }

    /**
     * Queues {@link #delete(int)} on the media worker.
     * Cancelling queued work prevents execution. Interrupting active work closes
     * the connection and cannot undo commands already accepted by the modem.
     * @param index message slot to remove
     * @return future completing with null after removing one message,
     * or exceptionally if closed, rejected or the modem command fails
     */
    public final CompletableFuture<Void> deleteAsync(final int index) {
        return modemAsync(() -> {
            delete(index);
            return null;
        });
    }

    /**
     * Queues {@link #deleteAll()} on the media worker.
     * Cancelling queued work prevents execution. Interrupting active work closes
     * the connection and cannot undo commands already accepted by the modem.
     * @return future completing with null after clearing message storage,
     * or exceptionally if closed, rejected or the modem command fails
     */
    public final CompletableFuture<Void> deleteAllAsync() {
        return modemAsync(() -> {
            deleteAll();
            return null;
        });
    }

    /**
     * Queues {@link #getSignalQuality()} on the media worker.
     * Cancelling queued work prevents execution. Interrupting active work closes
     * the connection and cannot undo commands already accepted by the modem.
     * @return future completing with signal strength and bit error rate,
     * or exceptionally if closed, rejected or the modem command fails
     */
    public final CompletableFuture<GXSMSSignalQualityInfo> getSignalQualityAsync() {
        return modemAsync(this::getSignalQuality);
    }

    /**
     * Queues {@link #getBatteryCharge()} on the media worker.
     * Cancelling queued work prevents execution. Interrupting active work closes
     * the connection and cannot undo commands already accepted by the modem.
     * @return future completing with battery capacity and power consumption,
     * or exceptionally if closed, rejected or the modem command fails
     */
    public final CompletableFuture<GXSMSBatteryInfo> getBatteryChargeAsync() {
        return modemAsync(this::getBatteryCharge);
    }

    /**
     * Queues {@link #getNetworkState()} on the media worker.
     * Cancelling queued work prevents execution. Interrupting active work closes
     * the connection and cannot undo commands already accepted by the modem.
     * @return future completing with modem registration state,
     * or exceptionally if closed, rejected or the modem command fails
     */
    public final CompletableFuture<NetworkState> getNetworkStateAsync() {
        return modemAsync(this::getNetworkState);
    }

    /**
     * Queues {@link #getInfo()} on the media worker.
     * Cancelling queued work prevents execution. Interrupting active work closes
     * the connection and cannot undo commands already accepted by the modem.
     * @return future completing with modem identification details,
     * or exceptionally if closed, rejected or the modem command fails
     */
    public final CompletableFuture<String[]> getInfoAsync() {
        return modemAsync(this::getInfo);
    }

    /**
     * Queues {@link #getMemoryCapacity()} on the media worker.
     * Cancelling queued work prevents execution. Interrupting active work closes
     * the connection and cannot undo commands already accepted by the modem.
     * @return future completing with used and total message slots,
     * or exceptionally if closed, rejected or the modem command fails
     */
    public final CompletableFuture<GXSMSMemoryInfo> getMemoryCapacityAsync() {
        return modemAsync(this::getMemoryCapacity);
    }

    /** {@inheritDoc} */
    @Override
    protected final String mediaMessage(final String key) {
        return GXMessages.get(key);
    }
}
