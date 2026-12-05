//Copyright 2026 CodeFrit and JSteg contributors
//SPDX-License-Identifier: Apache-2.0
package pngutil;
import java.nio.charset.StandardCharsets;
import java.util.List;

interface throwableTask { //functional interface to call read funcs
	void run(PngImage image);
}

public class Steganography {
	
	public static PngImage write_ztxt(PngImage image, String data, String type) { //Override ztxt of image container
		switch(type) {
			case "Text":
				String[] pairs = data.split("\\R"); //OS agnostic new line split
				if(pairs.length%2 != 0) {
					throw new RuntimeException(
					"Invalid key/value count!\nThe number of lines must be divisble by 2");
				}
				image.setZtxt(pairs);
				break;
			case "Hex":
				image.setZtxt(ztxt_intermediate(data, 2)); //Add generic key and parse string into hex
				break;
			case "Binary":
				image.setZtxt(ztxt_intermediate(data, 8)); //Add generic key and parse string into binary
				break;
		}
		return image;
	}
	
	public static String[] read_ztxt(PngImage image) { //Read ztxt from conatiner
		String[] text = image.getZtxt();
		System.out.println("Attempting to find zTXt...");
		if (text.length > 0) {
			System.out.println("Found zTXt:");
		    for (String s : text) {
		        System.out.println("String: "+s); //String representation

		        byte[] bytes = s.getBytes(StandardCharsets.ISO_8859_1);
		        StringBuilder hex = new StringBuilder(bytes.length * 3); //Hex representation

		        for (int i = 0; i < bytes.length; i++) {
		            hex.append(String.format("%02X ", bytes[i]&0xFF)); //e.g. AB CD
		        }

		        System.out.println("Hex: "+hex);
		    }
		}else {
			System.out.println("Couldn't find zTXt");
		}
		return text;
	}
	
	public static PngImage write_lsb(PngImage image, String data, String type) { //Write MSB of payload data into LSB of image sample
		int chan = image.getChannels(), row_capacity = image.getWidth()*chan; //1 LSB per sample so, capacity is width in pixels * channels per pixel
		
		byte[] hide = buff_intermediate(data, type); //parse string into byte[] of data
		
		byte[] plte_data = image.getPlte();
		byte[][] image_data = null; 
		boolean plte = plte_data != null;
		
		if(plte) { //handle palette image
			if(hide.length*8 > plte_data.length) { //length of plte determines capacity instead of row capacity
				throw new RuntimeException(
				"Input data length is greater than palette image LSB capacity ("
						+plte_data.length+" bits)");
			}
		}else { //other color types
			int capacity = row_capacity*image.getHeight(); //total image capacity
			if(hide.length*8 > capacity) { //bit-depth 8 (more depths coming soon)
				throw new RuntimeException(
					"Input data length is greater than image LSB capacity ("+capacity+" bits)");
			}
			image_data = image.getData();
		}
		
		//write payload
		for (int i = 0; i < hide.length; i++){
            int slide = i*8; //bit-depth 8 (more depths coming soon)
            for(int j = 0; j < 8; j++){ //8 bits per sample
                int msb = (hide[i]&(0x80>>j))>>(7-j); //extract payload MSB
                int pos = j+slide; //pos in image data as if it was a flat array
                if(plte) {
                	int no_lsb = plte_data[pos]&0xFE; //it is a flat array here
	                plte_data[pos] = (byte) (no_lsb | msb);
                }else {
                	 int col = pos%row_capacity, row = pos/row_capacity; //unflatten to get indicies
                	 int no_lsb = image_data[row][col]&0xFE; //maskout LSB
                     image_data[row][col]= (byte) (no_lsb | msb); //write MSB into LSB
                }
            }
		}
		
		return image;
	}
	
	public static String read_lsb(PngImage image) { //Write LSB from image sample to MSB of acummulator then store
		
		String out = "";
		System.out.println("Attempting to find LSB data...");
		
		byte[] plte_data = image.getPlte();
		byte[][] image_data = null; 
		boolean plte = plte_data != null;
		
		if(!plte) { //lazy read
			image_data = image.getData();
		}
		
		//read header
		int len = 0, lsb = 0, row_size = image.getWidth()*image.getChannels(); //(int) Math.ceil((width * channels * bitDepth) / 8); bit-depth = 8 (more depths coming soon) 
		for (int i = 0; i < 32; i++) { //accum first 4 bytes (32 bits) into len
			if(plte) {
				lsb = plte_data[i]&0x1; //get image LSB
			}else {
				int col = i%row_size, row = i/row_size; //unflatten to get indicies
				lsb = image_data[row][col]&0x1;
			}
			len = (len<<1) | lsb; //write LSB into MSB
			
		}
		
		int magic = len&0xFF000000; //extract upper 4 bits to get magic
		
		if(magic != 0xFE000000) { //check if magic is valid
			System.out.println("Couldn't find LSB data (missing signature)");
			return out;
		}
		
		len = len & 0x00FFFFFF; //mask out upper 4 bits to get true payload length
		
		System.out.println("Reading "+len+" bytes...");
		
		//read paylod
		byte[] raw_data = new byte[len];
		for (int i = 0; i < len; i++) {
			int accum = 0, slide = 32+i*8; //skip first 4 bytes, bit-depth 8 (more depths coming soon)
			for (int j = 0; j < 8; j++) { //8 bits per sample
				int pos = j+slide; //pos in image data as if it was a flat array
				if(plte) {
					lsb = plte_data[pos]&0x1; //get image lsb
				}else {
					int col = pos%row_size, row = pos/row_size; //unflatten to get indicies
					lsb = image_data[row][col]&0x1;
				}
				accum = (accum<<1) | lsb; //write LSB into MSB
			}
			raw_data[i] = (byte) (accum&0xff); //store full accumulated byte
		}
		
		System.out.println("String: "+new String(raw_data)); //String representation
		
		StringBuilder hex = new StringBuilder(raw_data.length * 3); //Hex representation

        for (int i = 0; i < raw_data.length; i++) {
            hex.append(String.format("%02X ", raw_data[i]&0xFF)); //e.g. AB CD
        }
        
        out = hex.toString();

        System.out.println("Hex: "+out);
			
		return out;
	}
	
	public static PngImage write_chanDiff(PngImage image, String data, String type) { //Write MSB of payload data into channel of difference of first two pixel channels
		
		int chan = 3, row_capacity = image.getWidth()*image.getChannels(), lim = 24; 
		/*1 payload bit requires one pixel to store using chan diff, 
		1 pixel contains channels * bit-depth bytes (bit-depth 8 (more depths coming soon))
		default is 24 (3chan*8bits for plte)*/
		
		byte[] hide = buff_intermediate(data, type); //parse string into byte[] of data
		
		byte[] plte_data = image.getPlte();
		byte[][] image_data = null; 
		boolean plte = plte_data != null;
		
		if(plte) { //lazy read
			int capacity = plte_data.length/3;
			if(hide.length*8 > capacity) {
				throw new RuntimeException(
				"Input data length is greater than palette image Chan Diff capacity ("
						+capacity+" bits)");
			}
		}else {
			chan = image.getChannels(); lim = 8*chan; //recalculate pixel size for other color types (at bit-depth 8 (more depths coming soon))
			if(chan < 2) {
				throw new RuntimeException(
						"Grayscale image can not encode Chan Diff data!");
			}
			
			int capacity = image.getWidth()*image.getHeight(); //(int) Math.ceil((width * channels * bitDepth) / 8); bit-depth = 8 (more depths coming soon) 
			if(hide.length*8 > capacity) {
				throw new RuntimeException(
					"Input data length is greater than image Chan Diff capacity ("+capacity+" bits)");
			}
			image_data = image.getData();
		}
		
		//write paylod
		for (int i = 0; i < hide.length; i++) {
			int slide = i*lim;
			for (int j = 0; j < lim; j+=chan) { //loop per row, stepping through pixels
				
				int slide2 = j/chan;
				int msb = (hide[i]&(0x80>>slide2))>>(7-slide2); //extract paylod MSB
				int pos = j+slide; //(int) Math.ceil((width * channels * bitDepth) / 8); bit-depth = 8 (more depths coming soon) 
				
				if(plte) {
					int c1 = plte_data[pos]&0xFF, c2 = plte_data[pos+1]&0xFF; //first and second channels
					c1 = nudge_chan(c1, c2, msb); //randomly add or subtract 1 from c1 so that parity of c1-c2 matches MSB bit
					plte_data[pos] = (byte) c1;
				}else {
					int col = pos%row_capacity, row = pos/row_capacity; //unflatten to get indicies
					int c1 = image_data[row][col]&0xFF, c2 = image_data[row][col+1]&0xFF; //c1 and c2 at bit-depth 8 (more depths coming soon)
					c1 = nudge_chan(c1, c2, msb);
					image_data[row][col] = (byte) c1; //override nudged channel
				}
			}
		}
		
		return image;
	}
	
	public static String read_chanDiff(PngImage image) { //Write channel of difference of first two channels to MSB of acummulator then store
		
		String out = "";
		System.out.println("Attempting to find Chan Diff data...");
		
		int len = 0, chan = 3, row_size = image.getWidth()*image.getChannels(), 
				lim = 24, sig_len = 96; //siglen = (int) Math.ceil((len bytes (4) * channels * bitDepth) / 8); bit-depth = 8 (more depths coming soon) 
		
		byte[] plte_data = image.getPlte();
		byte[][] image_data = null; 
		boolean plte = plte_data != null;
		
		if(!plte) { //lazy read
			chan = image.getChannels(); lim = 8*chan; sig_len = lim*4; //recalculate values for other color types
			if(chan < 2) {
				System.out.println("Grayscale images can not contain Chan Diff data!");
				return out;
			}
			image_data = image.getData();
		}
		
		//read payload
		for (int i = 0; i < sig_len; i+=chan) { //accum first 4 bytes (32 bits) into len
			int c1 = 0, c2 = 0;
			if(plte) {
				c1 = plte_data[i]&0xFF; c2 = plte_data[i+1]&0xFF; //first and second channels
			}else {
				int col = i%row_size, row = i/row_size; //unflatten to get indicies
				c1 = image_data[row][col]&0xFF; c2 = image_data[row][col+1]&0xFF; //c1 and c2 at bit-depth 8 (more depths coming soon)
			}
			int parity = Math.abs(c1 - c2)&0x1; //in chan diff payload MSB = chan diff parity
			len = (len<<1) | parity; //accum MSB
		}
		
		int magic = len&0xFF000000; //extract upper 4 bits to get magic
		
		if(magic != 0xFE000000) { //check if magic is valid
			System.out.println("Couldn't find Chan Diff data (missing signature)");
			return out;
		}
		
		len = len & 0x00FFFFFF; //mask out upper 4 bits to get true payload length
		
		System.out.println("Reading "+len+" bytes...");
		
		byte[] raw_data = new byte[len];
		for (int i = 0; i < raw_data.length; i++) {
			int accum = 0, slide = sig_len+i*lim; //skip header bytes
			for (int j = 0; j < lim; j+=chan) { //step through pixels
				int pos = slide+j; //pos in image data as if it was a flat array
				int c1 = 0, c2 = 0;
				if(plte) {
					c1 = plte_data[pos]&0xFF; c2 = plte_data[pos+1]&0xFF; //first and second channels
				}else {
					int col = pos%row_size, row = pos/row_size; //unflatten to get indicies
					c1 = image_data[row][col]&0xFF; c2 = image_data[row][col+1]&0xFF; //c1 and c2 at bit-depth 8 (more depths coming soon)
				}
				int parity = Math.abs(c1 - c2)&0x1; //in chan diff payload MSB = chan diff parity
				accum = (accum<<1) | parity; //accum MSB
			}
			raw_data[i] =  (byte) (accum&0xff); //store full accumulated byte
		}
		
		System.out.println("String: "+new String(raw_data)); //String representation
		
		StringBuilder hex = new StringBuilder(raw_data.length * 3); //Hex representation

        for (int i = 0; i < raw_data.length; i++) {
            hex.append(String.format("%02X ", raw_data[i]&0xFF)); //e.g. AB CD
        }
        
        out = hex.toString();

        System.out.println("Hex: "+out);
			
		return out;
	}
	
	public static void read_all(PngImage image) { //Run all read functions using the created interface
	    List<throwableTask> tasks = List.of(
	        Steganography::read_ztxt,
	        Steganography::read_lsb,
	        Steganography::read_chanDiff
	    ); //register read funcs in functional interface list

	    for (int i = 0; i < tasks.size(); i++) {
	        throwableTask task = tasks.get(i);
	        task.run(image); //call func
	        if (i < tasks.size()-1) {
	            System.out.println(); //new line between results
	        }
	    }
	}
	
	public static String[] ztxt_intermediate(String data, int step) { //add generic key and call parse func
		String[] text = {"Content:", ""};
		byte[] parsed_text = parse_text(data, step);
		text[1] = new String(parsed_text, StandardCharsets.ISO_8859_1);
		return text;
	}
	
	public static byte[] buff_intermediate(String data, String type) { //call parse func and store in byte[]
		byte hide[] = null;
		switch(type) {
			case "Hex":
				hide = parse_text(data, 2); //2 hex digits = 1 byte
				break;
			case "Binary":
				hide = parse_text(data, 8); //8 bin digits = 1 byte
				break;
			default: //return as is
				hide = (data).getBytes();
		}
		
		byte[] len = PngDecoder.deconstruct_int(hide.length); //data length as 4 bytes (big-endian)
		byte[] result = new byte[len.length + hide.length]; //output buff
		
		System.arraycopy(len, 0, result, 0, len.length); //Fast arraycopy (copy length to start (header))
		System.arraycopy(hide, 0, result, len.length, hide.length); //copy rest of data
		
		hide = result;
		hide[0] = -2; //magic 0xFE (i.e. only 3 bytes are actually used for length)
		return hide;
	}
	
	public static byte[] parse_text(String data, int step) { //parse string into hex or bin
		data = data.replace(" ", "").replaceFirst("^(0[xXbB])", ""); //remove 0x and 0b
		int parity = data.length()%step, rad = step==8 ? 2 : 16; //step of 8 means binary else hex
		if(parity != 0) { //add leading zero(s) to make input length even
			data = "0".repeat(step-parity)+data;
		}
		byte[] buff = new byte[data.length()/step];
		for (int i = 0; i < data.length()-1; i+=step) {
			String chunk = data.substring(i, i+step); //parse step chars
			buff[i/step] = (byte) Integer.parseInt(chunk, rad); //parse string
		}
		return buff;
	}
	
	public static int nudge_chan(int c1, int c2, int msb) { //randomly add or subtract 1 from c1 so that parity of c1-c2 matches MSB bit
		int parity = Math.abs(c1 - c2)&0x1;
		if(msb != parity) {
			if(c1 == 255) { //ceil
				c1--;
			}else if(c1 == 0) { //floor
				c1++;
			}else {
				int diff = (int) (Math.random()*2); //only two outcomes
				c1 = diff==1 ? c1+1 : c1-1; //nudge c1
			}
		}
		return c1;
	}
}