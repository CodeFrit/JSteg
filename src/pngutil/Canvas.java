//Copyright 2026 CodeFrit and JSteg contributors
//SPDX-License-Identifier: Apache-2.0
package pngutil;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.File;
import javax.swing.*;

@SuppressWarnings("serial")
public class Canvas extends JPanel implements KeyListener, MouseListener {
	
	private JLabel lbl = new JLabel("");
	public static File sel;
	public static PngImage decoded_image; //Global canvas decode buffer
	public static String[] channel_labels = {"All","R","G","B"};
	public static boolean is_main = false;
	private static final double INCREMENT = 0.125;
	private double offsetX = 0, offsetY = 0, pixelWidth = 0.5, pixelHeight = 0.5;
	private int channel_idx = 0;
	private boolean drag = false;
	
	public static void main(String[] args) {
		
		Canvas game = new Canvas();
		JFrame frame = new JFrame();
		frame.add(game);
		frame.addKeyListener(game);
		frame.addMouseListener(game);
		frame.setSize(2000, 2000);
		frame.setTitle("Image Viewer");
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.setVisible(true);
		is_main = true; //flag that enables certain features (e.g. image selector popup) if launched from main
		sel = new File(System.getProperty("user.home")+"\\Pictures");
		
		while(true) { //repaint loop and mouse drag handling for main
			
			game.drag_img();
			
			game.repaint();
			
			try {
				Thread.sleep(10);
			} catch (InterruptedException e) {
				System.err.println("Awake!: "+e);
			}
			
		}
		
	}
	
	public Canvas() { //init Jlabel
		lbl.setForeground(Color.white);
		lbl.setFont(new Font("Dialog", Font.BOLD, 12));
		add(lbl);
	}
	
	public void drag_img() { //poll pointer and store coords
		lbl.setText("Pixel Width: " + pixelWidth + " | Pixel Height: "
				+ pixelHeight + " | Channels: " + channel_labels[channel_idx]);
		if(drag) {
			PointerInfo pi = MouseInfo.getPointerInfo();
			Point p = pi.getLocation();
			offsetX = p.getX();
			offsetY = p.getY()-20;
		}
	}
	
	@Override
    public void paint (Graphics g){
        super.paint(g);
        setBackground(Color.decode("#202020"));
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
        RenderingHints.VALUE_ANTIALIAS_OFF);
        
        if(decoded_image != null) {
        	byte[][] data = decoded_image.getData();
        	int channels = decoded_image.getChannels();
		    int height = data.length;
		    int width = data[0].length / channels;
		
		    for (int y = 0; y < height; y++) { //row-major rendering, pixel by pixel (performance improvements coming soon)
		        byte[] row = data[y];
		
		        for (int x = 0; x < width; x++) {
		
		            int index = x*channels; //pixel index
		            
		            int r = 0, gg = 0, b = 0, a = 255;
		
		            if(decoded_image.getPlte() != null) { //palette image handling
		            	byte[] plte = decoded_image.getPlte();
		            	int offset = (row[index]&0xFF)*3; //use sample value to index into paltte array
		            	
		            	r = plte[offset]&0xFF;
			            gg = plte[offset+1]&0xFF;
			            b = plte[offset+2]&0xFF;
			            
			            if(decoded_image.getTrns() != null) { //handle tRNS ancillary chunk
			            	byte[] trns = decoded_image.getTrns();
			            	offset = row[index]&0xFF;
			            	
			            	if(offset < trns.length) { //handle tRNS chunck smaller than plte
			            		a = trns[offset]&0xFF;
			            	}
			            }
		            }else { //All other images
		            	if(channels <= 2) { //grey scale and grey scale + alpha
		            		r = row[index]&0xFF;
				            gg = row[index]&0xFF;
				            b = row[index]&0xFF;
		            	}else { //standard rgb
							r = row[index]&0xFF;
				            gg = row[index+1]&0xFF;
				            b = row[index+2]&0xFF;
						}
		            	
		            	if (channels == 2 || channels == 4) { //set alpha for rgba and greyscale+alpha
		            	    a = row[index+channels-1]&0xFF;
		            	}
		            }
		            
		            switch(channel_idx) { //conditionally render channels based on user input
			            case 1: //r
			            	gg = 0;
			            	b = 0;
			            	break;
			            case 2: //g
			            	r = 0;
			            	b = 0;
			            	break;
			            case 3: //b
			            	r = 0;
			            	gg = 0;
			            	break;
		            }
		
		            g2d.setColor(new Color(r, gg, b, a));
		
		            Rectangle2D pixel = new Rectangle2D.Double(
		                offsetX + x * pixelWidth,
		                offsetY + y * pixelHeight,
		                pixelWidth,
		                pixelHeight
		            ); //drag offest + pos (controlled via keyboard)
		
		            g2d.fill(pixel);
		        }
		    }
		}
	}

	@Override
	public void keyTyped(KeyEvent e) {
		
	}

	@Override
	public void keyPressed(KeyEvent e) {
		int kc = e.getKeyCode();
		
		switch (kc) {
			case KeyEvent.VK_Q: //change image menu popup
				if(!is_main) {break;}
				new ImagePicker();
			break;
			case KeyEvent.VK_C: //switch through channel options
				channel_idx = channel_idx > 2 ? 0 : channel_idx+1;
			break;
			case KeyEvent.VK_DOWN: //increase pixel height (mapped to down as higher y is lower down the screen)
				pixelHeight += INCREMENT;
			break;
			case KeyEvent.VK_UP: //decrease pixel height (mapped to up as low y is higher up the screen)
				if(pixelHeight > INCREMENT) {
					pixelHeight -= INCREMENT;
				}
			break;
			case KeyEvent.VK_RIGHT: //increase pixel width (mapped to right as higher x is more rightwards on the screen)
				pixelWidth += INCREMENT;
			break;
			case KeyEvent.VK_LEFT: //decrease pixel width (mapped to left as lower x is more leftwards on the screen)
				if(pixelWidth > INCREMENT) {
					pixelWidth -= INCREMENT;
				}
			break;
			case KeyEvent.VK_R: //reset pos and dims to default
				offsetX = 0;
				offsetY = 0;
				pixelWidth = 1;
				pixelHeight = 1;
				drag = false;
			break;
		}
		
	}

	@Override
	public void keyReleased(KeyEvent e) {
		
	}

	@Override
	public void mouseClicked(MouseEvent e) {
		
	}

	@Override
	public void mousePressed(MouseEvent e) { //flag to engage drag func
		drag = true;
		
	}

	@Override
	public void mouseReleased(MouseEvent e) { //flag to disengage drag func
		drag = false;
		
	}

	@Override
	public void mouseEntered(MouseEvent e) {
		
	}

	@Override
	public void mouseExited(MouseEvent e) {
		
	}
}	