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

package gurux.sms.example.java;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.DefaultListModel;
import javax.swing.JOptionPane;
import javax.swing.Timer;

import gurux.common.IGXMediaListener;
import gurux.common.MediaStateEventArgs;
import gurux.common.PropertyChangedEventArgs;
import gurux.common.ReceiveEventArgs;
import gurux.common.TraceEventArgs;
import gurux.common.enums.MediaState;
import gurux.sms.GXSMSBatteryInfo;
import gurux.sms.GXSMSMessage;
import gurux.sms.GXSMSSignalQualityInfo;
import gurux.sms.enums.NetworkState;

/**
 *
 * Gurux SMS example for Java.
 */
public class GuruxSmsExampleJava extends javax.swing.JFrame
        implements IGXMediaListener, ActionListener {
    /**
     * Serialization identifier retained for compatibility with existing saved objects.
     */
    private static final long serialVersionUID = 1L;
    /**
     * Swing timer used to refresh message statistics on the event dispatch thread.
     */
    Timer messageTimer;
    /**
     * Swing timer used to refresh modem status on the event dispatch thread.
     */
    Timer statusTimer;

    /**
     * {@inheritDoc}
     */
    @Override
    public void onError(Object sender, Exception ex) {
        sms.closeAsync();
        support.error(ex);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onReceived(Object sender, ReceiveEventArgs e) {
        support.ui(() -> {
            try {
                DefaultListModel<String> m =
                        (DefaultListModel<String>) receivedTB.getModel();
                GXSMSMessage msg = (GXSMSMessage) e.getData();
                m.add(m.size(), msg.toString());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });
    }

    /*
     * Read statistics.
     */
    /**
     * {@inheritDoc}
     */
    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == statusTimer) {
            if (statusPending) { return; }
            statusPending = true;
            support.observe(sms.getSignalQualityAsync()
                    .thenCombine(sms.getBatteryChargeAsync(), (signal, charge) -> new Object[] { signal, charge })
                    .thenCombine(sms.getNetworkStateAsync(), (pair, state) -> new Object[] { pair[0], pair[1], state })
                    .thenAcceptAsync(values -> {
                if (sms.isOpen()) {
                    GXSMSSignalQualityInfo signal = (GXSMSSignalQualityInfo) values[0];
                    GXSMSBatteryInfo charge = (GXSMSBatteryInfo) values[1];
                    rssi.setText(GXExampleSupport.message("Signal", signal.getRssi()));
                    ber.setText(GXExampleSupport.message("BitError", signal.getBer()));
                    battery.setText(GXExampleSupport.message("Battery", charge.getBatteryCapacity()));
                    power.setText(GXExampleSupport.message("Power", charge.getAveragePowerConsumption()));
                    network.setText(GXExampleSupport.message("Network" + ((NetworkState) values[2]).name()));
                }
            }, javax.swing.SwingUtilities::invokeLater), () -> statusPending = false);
        } else if (e.getSource() == messageTimer) {
            receivedStat.setText(java.text.NumberFormat.getIntegerInstance().format(sms.getMessagesReceived()));
            sentStat.setText(java.text.NumberFormat.getIntegerInstance().format(sms.getMessagesSent()));
            sms.resetMessageCounters();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onMediaStateChange(Object sender, MediaStateEventArgs e) {
        support.ui(() -> {
            try {
                boolean isOpen = e.getState() == MediaState.OPEN;
                // OpenBtm
                openBtn.setEnabled(!isOpen);
                // Close Btn.
                closeBtn.setEnabled(isOpen);
                // Send Btn.
                sendBtn.setEnabled(isOpen);
                // Read Btn.
                readBtn.setEnabled(isOpen);
                // Delete Btn.
                deleteBtn.setEnabled(isOpen);
                // Info Btn.
                infoBtn.setEnabled(isOpen);
                sendTB.setEnabled(isOpen);

                if (isOpen) {
                    statusTimer = new Timer(10000, this);
                    statusTimer.setInitialDelay(1000);
                    statusTimer.start();
                    messageTimer = new Timer(60000, this);
                    messageTimer.setInitialDelay(1000);
                    messageTimer.start();
                } else {
                    if (statusTimer != null) {
                        statusTimer.stop();
                        statusTimer = null;
                    }
                    if (messageTimer != null) {
                        messageTimer.stop();
                        messageTimer = null;
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });
    }

    // We do not use trace at the moment.
    /**
     * {@inheritDoc}
     */
    @Override
    public void onTrace(Object sender, TraceEventArgs e) {

    }

    // We do not need notify if property is changed.
    /**
     * {@inheritDoc}
     */
    @Override
    public void onPropertyChanged(Object sender, PropertyChangedEventArgs e) {

    }

    /**
     * Transport owned by this example and released when the example closes.
     */
    gurux.sms.GXSMS sms = new gurux.sms.GXSMS();

    /**
     * Creates new form test
     */
    public GuruxSmsExampleJava() {
        initComponents();
        sms.addListener(this);
        DefaultListModel<String> listModel = new DefaultListModel<String>();
        receivedTB.setModel(listModel);
        DefaultListModel<String> m =
                (DefaultListModel<String>) receivedTB.getModel();
        m.clear();
        onMediaStateChange(sms, new MediaStateEventArgs(MediaState.CLOSED));
    }

    /**
     * Creates and arranges the window controls and registers their action listeners.
     */
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        openBtn = new javax.swing.JButton();
        sendTB = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        receivedTB = new javax.swing.JList<String>();
        closeBtn = new javax.swing.JButton();
        propertiesBtn = new javax.swing.JButton();
        sendBtn = new javax.swing.JButton();
        readBtn = new javax.swing.JButton();
        deleteBtn = new javax.swing.JButton();
        infoBtn = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();
        sentStat = new javax.swing.JLabel();
        receivedStat = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        rssi = new javax.swing.JLabel();
        ber = new javax.swing.JLabel();
        battery = new javax.swing.JLabel();
        power = new javax.swing.JLabel();
        network = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        jLabel1.setText(GXExampleSupport.message("LabelReceived"));

        openBtn.setText(GXExampleSupport.message("LabelOpen"));
        openBtn.setName("openBtn"); // NOI18N
        openBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                openBtnActionPerformed(evt);
            }
        });

        jLabel2.setText(GXExampleSupport.message("LabelSend"));

        receivedTB.setModel(new javax.swing.AbstractListModel<String>() {
            /**
             * Serialization identifier retained for compatibility with existing saved objects.
             */
            private static final long serialVersionUID = 1L;
            /**
             * Initial empty list data used before the received message model is installed.
             */
            String[] strings = new String[0];

            /**
             * {@inheritDoc}
             */
            public int getSize() {
                return strings.length;
            }

            /**
             * {@inheritDoc}
             */
            public String getElementAt(int i) {
                return strings[i];
            }
        });
        jScrollPane1.setViewportView(receivedTB);

        closeBtn.setText(GXExampleSupport.message("LabelClose"));
        closeBtn.setName(""); // NOI18N
        closeBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                closeBtnActionPerformed(evt);
            }
        });

        propertiesBtn.setText(GXExampleSupport.message("LabelProperties"));
        propertiesBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                propertiesBtnActionPerformed(evt);
            }
        });

        sendBtn.setText(GXExampleSupport.message("LabelSend"));
        sendBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                sendBtnActionPerformed(evt);
            }
        });

        readBtn.setText(GXExampleSupport.message("LabelRead"));
        readBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                readBtnActionPerformed(evt);
            }
        });

        deleteBtn.setText(GXExampleSupport.message("LabelDelete"));
        deleteBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                deleteBtnActionPerformed(evt);
            }
        });

        infoBtn.setText(GXExampleSupport.message("LabelInfo"));
        infoBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                infoBtnActionPerformed(evt);
            }
        });

        jLabel3.setText(GXExampleSupport.message("LabelMessagestatisticsinlastminute"));

        sentStat.setText(GXExampleSupport.message("LabelSent"));

        receivedStat.setText(GXExampleSupport.message("LabelReceived"));

        jLabel4.setText(GXExampleSupport.message("LabelModemStatus"));

        rssi.setText(GXExampleSupport.message("Labelrssi"));

        ber.setText(GXExampleSupport.message("Labelber"));

        battery.setText(GXExampleSupport.message("Labelbattery"));

        power.setText(GXExampleSupport.message("Labelpower"));

        network.setText(GXExampleSupport.message("Labelnetwork"));

        javax.swing.GroupLayout layout =
                new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup().addContainerGap()
                        .addGroup(layout.createParallelGroup(
                                javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel1)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                Short.MAX_VALUE)
                                        .addComponent(sendBtn))
                                .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout
                                                .createParallelGroup(
                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addGroup(layout
                                                        .createSequentialGroup()
                                                        .addComponent(sendTB)
                                                        .addGap(24, 24, 24))
                                                .addComponent(jScrollPane1,
                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                        289, Short.MAX_VALUE)
                                                .addGroup(
                                                        javax.swing.GroupLayout.Alignment.LEADING,
                                                        layout.createSequentialGroup()
                                                                .addGroup(layout
                                                                        .createParallelGroup(
                                                                                javax.swing.GroupLayout.Alignment.TRAILING)
                                                                        .addGroup(
                                                                                javax.swing.GroupLayout.Alignment.LEADING,
                                                                                layout.createParallelGroup(
                                                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                                                        .addGroup(
                                                                                                layout.createSequentialGroup()
                                                                                                        .addComponent(
                                                                                                                sentStat)
                                                                                                        .addGap(77,
                                                                                                                77,
                                                                                                                77)
                                                                                                        .addComponent(
                                                                                                                receivedStat))
                                                                                        .addComponent(
                                                                                                jLabel3))
                                                                        .addGroup(
                                                                                javax.swing.GroupLayout.Alignment.LEADING,
                                                                                layout.createSequentialGroup()
                                                                                        .addGap(10,
                                                                                                10,
                                                                                                10)
                                                                                        .addComponent(
                                                                                                jLabel2)))
                                                                .addPreferredGap(
                                                                        javax.swing.LayoutStyle.ComponentPlacement.RELATED,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        Short.MAX_VALUE)))
                                        .addGroup(layout
                                                .createParallelGroup(
                                                        javax.swing.GroupLayout.Alignment.LEADING)
                                                .addComponent(readBtn,
                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addComponent(deleteBtn,
                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addComponent(infoBtn,
                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addComponent(propertiesBtn,
                                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addGroup(
                                                        javax.swing.GroupLayout.Alignment.TRAILING,
                                                        layout.createParallelGroup(
                                                                javax.swing.GroupLayout.Alignment.LEADING)
                                                                .addComponent(
                                                                        openBtn)
                                                                .addComponent(
                                                                        closeBtn))))
                                .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout
                                                .createParallelGroup(
                                                        javax.swing.GroupLayout.Alignment.LEADING)
                                                .addComponent(jLabel4)
                                                .addGroup(layout
                                                        .createSequentialGroup()
                                                        .addGroup(layout
                                                                .createParallelGroup(
                                                                        javax.swing.GroupLayout.Alignment.LEADING,
                                                                        false)
                                                                .addComponent(
                                                                        rssi,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        Short.MAX_VALUE)
                                                                .addComponent(
                                                                        ber,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        Short.MAX_VALUE))
                                                        .addGap(72, 72, 72)
                                                        .addGroup(layout
                                                                .createParallelGroup(
                                                                        javax.swing.GroupLayout.Alignment.LEADING)
                                                                .addComponent(
                                                                        power)
                                                                .addGroup(
                                                                        layout.createSequentialGroup()
                                                                                .addComponent(
                                                                                        battery)
                                                                                .addGap(80,
                                                                                        80,
                                                                                        80)
                                                                                .addComponent(
                                                                                        network)))))
                                        .addGap(0, 0, Short.MAX_VALUE)))
                        .addContainerGap()));
        layout.setVerticalGroup(layout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup().addGap(14, 14, 14)
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                .addGroup(layout.createSequentialGroup()
                                        .addComponent(jLabel2)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(sendTB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                52,
                                                javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(9, 9, 9))
                                .addGroup(layout.createSequentialGroup()
                                        .addComponent(openBtn).addGap(5, 5, 5)
                                        .addComponent(closeBtn)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(propertiesBtn)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)))
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel1,
                                        javax.swing.GroupLayout.Alignment.TRAILING)
                                .addComponent(sendBtn,
                                        javax.swing.GroupLayout.Alignment.TRAILING))
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(layout.createSequentialGroup()
                                        .addComponent(jScrollPane1,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                97,
                                                javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(18, 18, 18)
                                        .addComponent(jLabel3)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addGroup(layout
                                                .createParallelGroup(
                                                        javax.swing.GroupLayout.Alignment.BASELINE)
                                                .addComponent(sentStat)
                                                .addComponent(receivedStat)))
                                .addGroup(layout.createSequentialGroup()
                                        .addComponent(readBtn)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(deleteBtn)
                                        .addPreferredGap(
                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(infoBtn)))
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLabel4)
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(rssi).addComponent(battery)
                                .addComponent(network))
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(ber).addComponent(power))
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /*
     * Open Media
     */
    /**
     * Handles the open action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void openBtnActionPerformed(java.awt.event.ActionEvent evt) {
        openBtn.setEnabled(false);
        support.observe(sms.openAsync(), () -> openBtn.setEnabled(!sms.isOpen()));
    }// GEN-LAST:event_OpenBtnActionPerformed

    /*
     * Close Media.
     */
    /**
     * Handles the close action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void closeBtnActionPerformed(java.awt.event.ActionEvent evt) {
        support.observe(sms.closeAsync(), () -> { });
    }// GEN-LAST:event_CloseBtnActionPerformed

    /*
     * Show media properties.
     */
    /**
     * Handles the properties action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void propertiesBtnActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_PropertiesBtnActionPerformed
        try {
            sms.properties(this);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }// GEN-LAST:event_PropertiesBtnActionPerformed

    /*
     * Send new SMS.
     */
    /**
     * Handles the send action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void sendBtnActionPerformed(java.awt.event.ActionEvent evt) {
        support.observeSend(sms.sendAsync(sendTB.getText().getBytes(java.nio.charset.StandardCharsets.UTF_8), null), () -> {
            javax.swing.JOptionPane.showMessageDialog(this, GXExampleSupport.message("SmsSent"));
        });
    }// GEN-LAST:event_SendBtnActionPerformed

    /*
     * Read available SMSs.
     */
    /**
     * Handles the read action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void readBtnActionPerformed(java.awt.event.ActionEvent evt) {
        support.observe(sms.readAsync().thenAcceptAsync(messages -> {
            for (GXSMSMessage message : messages) {
                onReceived(sms, new ReceiveEventArgs(message, null));
            }
        }, javax.swing.SwingUtilities::invokeLater), () -> { });
    }// GEN-LAST:event_ReadBtnActionPerformed

    /*
     * Delete SMSs.
     */
    /**
     * Handles the delete action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void deleteBtnActionPerformed(java.awt.event.ActionEvent evt) {
        if (JOptionPane.showConfirmDialog(this, GXExampleSupport.message("ConfirmDelete"),
                GXExampleSupport.message("Delete"), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            support.observe(sms.deleteAllAsync().thenRunAsync(() ->
                JOptionPane.showMessageDialog(this, GXExampleSupport.message("Deleted")), javax.swing.SwingUtilities::invokeLater), () -> { });
        }
    }// GEN-LAST:event_DeleteBtnActionPerformed

    /**
     * Joins the supplied values using the given separator, preserving their order.
     *
     * @param list values to join in order
     * @param conjunction separator inserted between values
     * @return values joined using the supplied separator
     */
    static public String join(String[] list, String conjunction) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (String item : list) {
            if (first) {
                first = false;
            } else {
                sb.append(conjunction);
            }
            sb.append(item);
        }
        return sb.toString();
    }

    /*
     * Show modem info.
     */
    /**
     * Handles the info action from the window controls.
     *
     * @param evt event delivered by the registered source
     */
    private void infoBtnActionPerformed(java.awt.event.ActionEvent evt) {
        support.observe(sms.getInfoAsync().thenAcceptAsync(info ->
            JOptionPane.showMessageDialog(this, join(info, "\r\n")), javax.swing.SwingUtilities::invokeLater), () -> { });
    }// GEN-LAST:event_InfoBtnActionPerformed

    /**
     * Starts the example application using the supplied command line options.
     *
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        // <editor-fold defaultstate="collapsed" desc=" Look and feel setting
        // code (optional) ">
        /*
         * If Nimbus (introduced in Java SE 6) is not available, stay with the
         * default look and feel. For details see
         * http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.
         * html
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager
                    .getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger
                    .getLogger(GuruxSmsExampleJava.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger
                    .getLogger(GuruxSmsExampleJava.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger
                    .getLogger(GuruxSmsExampleJava.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger
                    .getLogger(GuruxSmsExampleJava.class.getName())
                    .log(java.util.logging.Level.SEVERE, null, ex);
        }
        // </editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            /**
             * {@inheritDoc}
             */
            public void run() {
                new GuruxSmsExampleJava().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    /**
     * Label displaying ber.
     */
    private javax.swing.JLabel ber;
    /**
     * Label displaying battery.
     */
    private javax.swing.JLabel battery;
    /**
     * Button that invokes the close action.
     */
    private javax.swing.JButton closeBtn;
    /**
     * Button that invokes the delete action.
     */
    private javax.swing.JButton deleteBtn;
    /**
     * Button that invokes the info action.
     */
    private javax.swing.JButton infoBtn;
    /**
     * Label displaying network.
     */
    private javax.swing.JLabel network;
    /**
     * Button that invokes the open action.
     */
    private javax.swing.JButton openBtn;
    /**
     * Label displaying power.
     */
    private javax.swing.JLabel power;
    /**
     * Button that invokes the properties action.
     */
    private javax.swing.JButton propertiesBtn;
    /**
     * Label displaying rssi.
     */
    private javax.swing.JLabel rssi;
    /**
     * Button that invokes the read action.
     */
    private javax.swing.JButton readBtn;
    /**
     * Label displaying the number of messages or bytes received during the interval.
     */
    private javax.swing.JLabel receivedStat;
    /**
     * Received messages displayed in arrival order.
     */
    private javax.swing.JList<String> receivedTB;
    /**
     * Button that invokes the send action.
     */
    private javax.swing.JButton sendBtn;
    /**
     * Text entered by the user for the outgoing message.
     */
    private javax.swing.JTextField sendTB;
    /**
     * Label displaying the number of messages or bytes sent during the interval.
     */
    private javax.swing.JLabel sentStat;
    /**
     * Label displaying the received data heading.
     */
    private javax.swing.JLabel jLabel1;
    /**
     * Label displaying the outgoing data heading.
     */
    private javax.swing.JLabel jLabel2;
    /**
     * Label displaying the statistics heading.
     */
    private javax.swing.JLabel jLabel3;
    /**
     * Label displaying the modem status heading.
     */
    private javax.swing.JLabel jLabel4;
    /**
     * Scrollable viewport containing the received message list.
     */
    private javax.swing.JScrollPane jScrollPane1;
    // End of variables declaration//GEN-END:variables
    /** UI dispatch, message formatting and bounded background modem work owned by this window. */
    private final GXExampleSupport support = new GXExampleSupport(this);
    /** Whether a status query is queued or running; accessed only on the event dispatch thread. */
    private boolean statusPending;

    /**
     * Releases the transport asynchronously before disposing this window.
     * UI work is dispatched to the event dispatch thread.
     */
    @Override
    public void dispose() {
        sms.closeAsync().whenComplete((result, failure) -> support.ui(() -> {
            support.close();
            super.dispose();
        }));
    }
}
