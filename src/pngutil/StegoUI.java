//Copyright 2026 CodeFrit and JSteg contributors
//SPDX-License-Identifier: Apache-2.0
package pngutil;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.Set;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.filechooser.FileNameExtensionFilter;

@SuppressWarnings("serial")
public class StegoUI extends JFrame {
	
	private PngImage decoded_image, encoded_image;
	private boolean canvas_open = false;
	private File op_fl = new File(System.getProperty("user.home")+"\\Pictures"), //Pictures folder on windows
			sv_fl = new File("");
	private JTextField fileTF;
	private JTextArea dataTF;
	private JComboBox<String> typeCombo, methodCombo;

	public StegoUI() {

	    try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
	    catch (Exception e) {} //system l&f
	    UIManager.put("FileChooser.readOnly", Boolean.TRUE);

	    StegoUI.setUIFont(new Font("Dialog", Font.PLAIN, 13)); //set font of all ui elements
	    
	    //UI code

	    JLabel fileLabel = new JLabel("File / Directory");

	    fileTF = new JTextField();

	    JButton browseBtn = new JButton("Browse...");

	    JPanel filePanel = new JPanel(new BorderLayout(8, 0));
	    filePanel.add(fileTF, BorderLayout.CENTER);
	    filePanel.add(browseBtn, BorderLayout.EAST);

	    JLabel dataLabel = new JLabel("Data");

	    dataTF = new JTextArea(12, 40);
	    dataTF.setLineWrap(true);
	    dataTF.setWrapStyleWord(true);
	    dataTF.setFont(new Font("Dialog", Font.PLAIN, 14));

	    JScrollPane dataScrollPane = new JScrollPane(dataTF,
	    	JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);

	    typeCombo = new JComboBox<>(new String[]{"Text", "Hex", "Binary"});

	    typeCombo.setPreferredSize(new Dimension(85, 32));

	    JPanel typePanel = new JPanel(new GridBagLayout());
	    typePanel.add(typeCombo);

	    JPanel dataPanel = new JPanel(new BorderLayout(10, 0));
	    dataPanel.add(dataScrollPane, BorderLayout.CENTER);
	    dataPanel.add(typePanel, BorderLayout.EAST);

	    JButton encodeBtn = new JButton("Encode");
	    JButton decodeBtn = new JButton("Decode");
	    JButton saveBtn = new JButton("Save");
	    JButton openCanvasBtn = new JButton("Open Canvas");
	    JButton findBtn = new JButton("Search Image");

	    encodeBtn.setPreferredSize(new Dimension(100, 32));
	    decodeBtn.setPreferredSize(new Dimension(100, 32));
	    saveBtn.setPreferredSize(new Dimension(100, 32));
	    openCanvasBtn.setPreferredSize(new Dimension(120, 32));
	    findBtn.setPreferredSize(new Dimension(120, 32));
	    
	    methodCombo = new JComboBox<>(
	    		new String[]{"None","zTXt", "LSB", "Channel Diff.", "All"});
	    JLabel methodLabel = new JLabel("Method:");
	    
	    methodCombo.setPreferredSize(new Dimension(132, 28));

	    JTextArea logArea = new JTextArea();
	    logArea.setEditable(false);
	    logArea.setLineWrap(true);
	    logArea.setWrapStyleWord(true);

	    JScrollPane logScrollPane = new JScrollPane(logArea, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
	        JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
	    );

	    JPanel logPanel = new JPanel(new BorderLayout());
	    logPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(),
	          "Log", TitledBorder.LEFT, TitledBorder.TOP)
	    );
	    logPanel.add(logScrollPane, BorderLayout.CENTER);
	    
	    PrintStream originalOut = System.out;

	    OutputStream capture = new OutputStream() { // outputstream interface to caputre System.out and re-direct it to the logarea
	        private final StringBuilder buffer = new StringBuilder();

	        @Override
	        public void write(int b) {
	            originalOut.write(b);

	            if (b == '\n') {
	                String text = buffer.toString();
	                buffer.setLength(0);
	                SwingUtilities.invokeLater(() -> {
	                	logArea.append(text + "\n");
	                	logArea.setCaretPosition(logArea.getDocument().getLength());
	                });
	            } else {
	                buffer.append((char) b);
	            }
	        }

	        @Override
	        public void flush() {originalOut.flush();}
	    };

	    System.setOut(new PrintStream(capture, true)); //override System.out with our interface

	    JPanel formPanel = new JPanel(new GridBagLayout());

	    GridBagConstraints gbc = new GridBagConstraints();
	    gbc.insets = new Insets(6, 6, 6, 6);
	    gbc.fill = GridBagConstraints.HORIZONTAL;
	    gbc.anchor = GridBagConstraints.WEST;

	    gbc.gridx = 0;
	    gbc.gridy = 0;
	    gbc.weightx = 0;
	    formPanel.add(fileLabel, gbc);

	    gbc.gridx = 1;
	    gbc.weightx = 1;
	    formPanel.add(filePanel, gbc);

	    gbc.gridx = 0;
	    gbc.gridy = 1;
	    gbc.weightx = 0;
	    gbc.anchor = GridBagConstraints.NORTHWEST;
	    formPanel.add(dataLabel, gbc);

	    gbc.gridx = 1;
	    gbc.weightx = 1;
	    gbc.weighty = 1;
	    gbc.fill = GridBagConstraints.BOTH;
	    formPanel.add(dataPanel, gbc);
	    
	    JPanel buttonPanel = new JPanel(new GridLayout(1, 2));
	    JPanel buttonPanelL = new JPanel(new FlowLayout(FlowLayout.LEFT));
	    JPanel buttonPanelR = new JPanel(new FlowLayout(FlowLayout.RIGHT));
	    
	    buttonPanelR.add(openCanvasBtn);
	    buttonPanelR.add(encodeBtn);
	    buttonPanelR.add(decodeBtn);
	    buttonPanelR.add(saveBtn);
	    
	    buttonPanelL.add(methodLabel);
	    buttonPanelL.add(methodCombo);
	    buttonPanelL.add(findBtn);
	    
	    buttonPanel.add(buttonPanelL);
	    buttonPanel.add(buttonPanelR);

	    JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
	    mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
	    
	    //End of UI code
	    
	    browseBtn.addActionListener(e -> { //standard file picker popup (pngs only)
	    	JFileChooser fc = new JFileChooser();
			fc.setCurrentDirectory(op_fl); //set current dir to dir last chosen file was in
			FileNameExtensionFilter fl = new FileNameExtensionFilter("Png Files (*.png)", "png");
			fc.setFileFilter(fl);
			
			int res = fc.showOpenDialog(this); //relative to main window
			
			if(res == JFileChooser.APPROVE_OPTION) {
				File sel = fc.getSelectedFile();
				fileTF.setText(sel.getAbsolutePath());
				op_fl = sel; //save dir of chosen file
			}
	    });
	    
	    decodeBtn.addActionListener(e -> { //get chosen file, read png & decode, store in decode buffer
	    	String pth = fileTF.getText().replace("\"", "");
			if(pth.isEmpty()) {
				return;
			}
			try {
				decoded_image = PngDecoder.read_image(pth);
				System.out.println();
			} catch (Exception ex) {
				ex.printStackTrace();
			}
	    });
	    
	    encodeBtn.addActionListener(e -> { //read decode buffer, apply stegano, store in encode buffer
			if(decoded_image != null) {
				try {
					System.out.println("Applying steganography...");
					encoded_image = (PngImage) decoded_image.clone();
					String data = dataTF.getText();
					String method = methodCombo.getSelectedItem().toString();
					String type = typeCombo.getSelectedItem().toString();
					boolean err = false;
					switch(method) {
						case "None":
							System.out.println("Applying no-op encoding...");
							break;
						case "zTXt":
							System.out.println("Writing zTXt...");
							try {
								encoded_image = Steganography.write_ztxt(encoded_image, data, type);
							} catch (Exception ex) {
								JOptionPane.showMessageDialog(this, ex.getMessage(),
										"Encoding Error", JOptionPane.ERROR_MESSAGE);
								err = true;
							}
							break;
						case "LSB":
							System.out.println("Writing LSB...");
							try {
								encoded_image = Steganography.write_lsb(encoded_image, data, type);
							} catch (Exception ex) {
								JOptionPane.showMessageDialog(this, ex.getMessage(),
										"Encoding Error", JOptionPane.ERROR_MESSAGE);
								err = true;
							}
							break;
						case "Channel Diff.":
							System.out.println("Writing Channel Diff...");
							try {
								encoded_image = Steganography.write_chanDiff(encoded_image, data, type);
							} catch (Exception ex) {
								JOptionPane.showMessageDialog(this, ex.getMessage(),
										"Encoding Error", JOptionPane.ERROR_MESSAGE);
								err = true;
							}
							break;
						default: //Catches 'All' method
							err = true;
							JOptionPane.showMessageDialog(this, 
								"The selected method: ("+method+") can not be used for encoding!", 
								"Invalid Method", JOptionPane.ERROR_MESSAGE);
					}
					if(!err) {
						System.out.println("Done\n");
					}else {
						System.out.println("Failed to apply steganography\n");
					}
				} catch (Exception ex) {
					ex.printStackTrace();
				}
			}
	    });
	    
	    saveBtn.addActionListener(e -> { //read encode buffer, re-encode as png and write to disk
	    	if(encoded_image != null) {
	    		JFileChooser fc = new JFileChooser();
				fc.setCurrentDirectory(sv_fl); //set current dir to dir last saved file was in
				FileNameExtensionFilter fl = new FileNameExtensionFilter("Png Files (*.png)", "png");
				fc.setFileFilter(fl);
				
				int res = fc.showSaveDialog(this);
				
				if(res == JFileChooser.APPROVE_OPTION) {
					File sel = fc.getSelectedFile();

				    if (!sel.getName().toLowerCase().endsWith(".png")) {
				        sel = new File(sel.getAbsolutePath() + ".png");
				    }
				    
				    sv_fl = sel; //save dir of saved file
				    
				    try {
				    	System.out.println("Saving file...");
				    	String pth = sel.getAbsolutePath();
						PngEncoder.write_image(encoded_image, pth);
						System.out.println("Wrote file to: "+pth);
						System.out.println();
					} catch (Exception ex) {
						ex.printStackTrace();
					}
				}
	    	}
	    });
	    
	    findBtn.addActionListener(e -> { //map user choice to method and perform selected method
	    	if(decoded_image != null) {
	    		String method = methodCombo.getSelectedItem().toString();
		    	switch(method) {
					case "zTXt":
						Steganography.read_ztxt(decoded_image);
						break;
					case "LSB":
						Steganography.read_lsb(decoded_image);
						break;
					case "Channel Diff.":
						Steganography.read_chanDiff(decoded_image);
						break;
					case "All":
						Steganography.read_all(decoded_image);
						break;
					default: //Catches 'None' method
						JOptionPane.showMessageDialog(this, 
							"The selected method: ("+method+") can not be used for searching!", 
							"Invalid Method", JOptionPane.ERROR_MESSAGE);
		    	}
		    	System.out.println();
	    	}
	    });
	    
	    openCanvasBtn.addActionListener(e -> { //read encode buffer, pass it to canvas for display
	    	if(encoded_image == null) {
	    		JOptionPane.showMessageDialog(this, 
						"Please encode your image to display it in the canvas", 
						"No Image To Display", JOptionPane.INFORMATION_MESSAGE);
	    		return;
	    	}
	    	if(!canvas_open) { //can only open one canvas at a time
	    		Canvas game = new Canvas();
				JFrame frame = new JFrame();
				frame.add(game);
				frame.addKeyListener(game);
				frame.addMouseListener(game);
				frame.setSize(2000, 2000);
				frame.setTitle("Image Viewer");
				frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
				
				Timer tim = new Timer(10, t -> { //refresh screen to show changes and handle mouse drag
					game.drag_img();
					
					game.repaint();
				});
				
				frame.addWindowListener(new WindowAdapter() { //cleanup
				    @Override
				    public void windowClosed(WindowEvent e) {
				        canvas_open = false;
				        tim.stop();
				    }
				});
				
				Canvas.decoded_image = encoded_image; //set global canvas decode buffer
				canvas_open = true;
				frame.setVisible(true);
				
				tim.start();
	    	}
			
	    });
	    
	    logArea.addKeyListener(new KeyListener() {
			
			@Override
			public void keyTyped(KeyEvent e) {}
			
			@Override
			public void keyReleased(KeyEvent e) {}
			
			@Override
			public void keyPressed(KeyEvent e) {
				if(e.getKeyCode() == KeyEvent.VK_ESCAPE) { //clear key
					logArea.setText("");
                	logArea.setCaretPosition(logArea.getDocument().getLength());
				}
			}
			
		});

	    mainPanel.add(formPanel, BorderLayout.NORTH);
	    mainPanel.add(logPanel, BorderLayout.CENTER);
	    mainPanel.add(buttonPanel, BorderLayout.SOUTH);

	    add(mainPanel);
	}
	
	public static void setUIFont(Font font) { //overrides all fonts in the swing UIManager to selected font
        Set<Object> keys = UIManager.getDefaults().keySet();
        for(Object key : keys) {
            Object value = UIManager.get(key);
            if (value instanceof Font) {
                UIManager.put(key, font);
            }
        }
    }
    
    public static void main(String[] args) {
    	StegoUI gui = new StegoUI();
		gui.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		gui.setTitle("JSteg V1 - Java Steganography");
		gui.setSize(955,676);
		gui.setLocationRelativeTo(null); //center on screen
		gui.setVisible(true);
	}
}