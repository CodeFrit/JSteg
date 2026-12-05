//Copyright 2026 CodeFrit and JSteg contributors
//SPDX-License-Identifier: Apache-2.0
package pngutil;
import java.awt.*;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

@SuppressWarnings("serial")
public class ImagePicker extends JFrame { //simple popup to choose image
	
	public ImagePicker() {
		
		UIManager.put("FileChooser.readOnly", true);
    	try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
    	catch (Exception e) { e.printStackTrace(); } //setting sys l&f
    	
    	StegoUI.setUIFont(new Font("Dialog", Font.PLAIN, 12));
    	
    	setLayout(new FlowLayout());
		
		JButton browse = new JButton("Browse"),
		select = new JButton("Select");
		
		JTextField tf = new JTextField(12);
		
		add(browse);
		add(tf);
		add(select);
		
		browse.addActionListener(e -> { //choose image file and write path to textfield
			JFileChooser fc = new JFileChooser();
			fc.setCurrentDirectory(Canvas.sel);
			FileNameExtensionFilter fl = new FileNameExtensionFilter("Png Files (*.png)", "png");
			fc.setFileFilter(fl);
			
			int res = fc.showOpenDialog(this);
			
			if(res == JFileChooser.APPROVE_OPTION) {
				Canvas.sel = fc.getSelectedFile(); //set global selected file of canvas (useable if canvas is main)
				tf.setText(Canvas.sel.getAbsolutePath());
			}
			
		});
		
		select.addActionListener(e -> { //read image path from textfield and use the path to decode png
			String pth = tf.getText().replace("\"", "");
			if(pth.isEmpty()) {
				return;
			}
			try {
				Canvas.decoded_image = PngDecoder.read_image(pth); //set global canvas decode buffer (from decoded png)
				dispose();
			} catch (Exception ex) {
				ex.printStackTrace();
			}
		});
		
		setSize(400, 150);
		setTitle("Image Picker");
		setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		setVisible(true);
		
	}
}