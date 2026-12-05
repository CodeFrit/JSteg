//Copyright 2026 CodeFrit and JSteg contributors
//SPDX-License-Identifier: Apache-2.0
package pngutil;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.zip.*;

public class PngDecoder {
	
	public static final byte[] PNG_SIGNATURE = {
	    (byte) 0x89, 0x50, 0x4E, 0x47,
	    0x0D, 0x0A, 0x1A, 0x0A
	}; //Png signature bytes

	public static PngImage read_image(String path) throws Exception {
		
		System.out.println("Decoding image...");
		
		FileInputStream strm = new FileInputStream(new File(path));
		
		byte[] data = strm.readAllBytes(); //png files are very small(Mb) so read all data into memory for faster decoding
		
		if(data.length < 8 || !compare_part(PNG_SIGNATURE, data, 0)) { //check for valid png signature
			strm.close();
			throw new RuntimeException("Invalid PNG signature!");
		}
		
		//IHDR chunk is always first so positions are known
		int width = reconstruct_int(data[16], data[17], data[18], data[19]); //read width bytes and accum
		int height = reconstruct_int(data[20], data[21], data[22], data[23]); //read height bytes and accum
		int bitDepth = data[24] & 0xFF;
		int colorType = data[25] & 0xFF;
		
		int channels = switch (colorType) {
		    case 0 -> 1; // grayscale
		    case 2 -> 3; // RGB
		    case 3 -> 1; // indexed color
		    case 4 -> 2; // grayscale + alpha
		    case 6 -> 4; // RGBA
		    default -> 3;
		};
			
		int bpp = (channels * bitDepth + 7) / 8; //calculate bytes per pixel
		int bpr = (int) Math.ceil((width * channels * bitDepth) / 8); //calculate bytes per row
		
		//debug out
		System.out.println("width      = " + width);
		System.out.println("height     = " + height);
		System.out.println("bitDepth   = " + bitDepth);
		System.out.println("colorType  = " + colorType);
		System.out.println("channels   = " + channels);
		System.out.println("bpp        = " + bpp);
		System.out.println("bpr        = " + bpr);
		System.out.println("Interlace  = " + (data[28]&0xff));
		
		if(bitDepth != 8) { //decoder only supports 8-bit images (support for other bit-depths coming soon)
			strm.close();
			throw new RuntimeException("Unsupported bit depth!");
		}
		
		int pos = 33; //pos after processing IHDR
	
		ByteArrayOutputStream zdat = new ByteArrayOutputStream(); //flexible byte[] for defalted data
		byte[] plte = null, trns = null; //standard inflated chunks
		ArrayList<String> ztxt_list = new ArrayList<String>();
		
		PngChunk chunk = new PngChunk(null, PngChunk.IDAT, 0); //fake chunk to enter loop
		while(chunk.getType() != PngChunk.IEND) { //exit on IEND chunk
			int len = 0;
			chunk = chunk(data, pos); //parse chunk and store in conatiner
			if(chunk != null) {
				switch(chunk.getType()) { //handle different chunk-types
					case PngChunk.IDAT:
						zdat.write(chunk.toArray()); //image data; write to deflated buff
						break;
					
					case PngChunk.PLTE:
						plte = chunk.toArray(); //inflated palette chunk; write to array
						break;
						
					case PngChunk.TRNS:
						trns = chunk.toArray(); //inflated ancilalry transparency chunk; write to array
						break;
						
					case PngChunk.ZTXT: //compressed text pair (1 chunk conatins strictly 1 pair)
						byte[] text_block = chunk.toArray(); //raw chunk data
						ByteArrayOutputStream text_strm = new ByteArrayOutputStream(text_block.length); //flexible reading buff
						boolean compressed = false; //key is inflated
						for(int i = 0; i<text_block.length; i++) {
							if(!compressed && text_block[i] == 0) { //check if key and hit \0 seperator
								
								ztxt_list.add(new String(text_strm.toByteArray(), 
								StandardCharsets.ISO_8859_1)); //dump buff, turn into string, store in list
								
								text_strm.reset(); //clear buffer for next operation
								compressed = true; //since ztxt is k\0\0v we know next is deflated v
								i++; //skip first \0 byte
								continue; //skip second \0 byte
							}
							text_strm.write(text_block[i]);
						}
						text_block = decompress(text_strm.toByteArray()); //remaining buff data is deflated value
						ztxt_list.add(new String(text_block, StandardCharsets.ISO_8859_1)); //get inflated value, turn into string, store in list
						break;
				}
					len = chunk.getLength();
			}else {
				chunk = new PngChunk(null, PngChunk.IDAT, 0); //original input data was null
			}
			
			pos += len+12; //bytes: length + type + crc
			
		}
		
		byte[] idat = zdat.toByteArray(); //inflate buff and store image data in raw flat byte[] for processing
		idat = decompress(idat);
		
		ArrayList<byte[]> image_rows = create_rows(idat, height, bpr, bpp); //turn raw byte[] into row-major representation
		
		byte[][] image = new byte[height][bpr]; //row-major buffer

		for (int y = 0; y < height; y++) { //write rows to buff
		    byte[] row = image_rows.get(y); 
		    image[y] = row;
		}
		
		strm.close();
		
		System.out.println("rows = "+image.length);
		System.out.println("cols = "+image[0].length);
		
		if(ztxt_list.size() > 0) {
			System.out.println("\nFound zTXt:");
			for(String s : ztxt_list) {
				System.out.println(s);
			}
		}
		
		return new PngImage(channels, image, plte, trns, ztxt_list.toArray(String[]::new)); //store data into image container
	}
	
	public static ArrayList<byte[]> create_rows(byte[] idat, 
		int height, int bpr, int bpp){ //turn compressed scanlines into raw image rows (at bit-depth 8 (more depths coming soon)
		
		int pos = 0; //offset in idat
		byte[] prev_row = null; //storage for previous row after processing
		ArrayList<byte[]> image_rows = new ArrayList<byte[]>();
		
		for(int y = 0; y<height; y++){ //row-major scanline de-filtering (bit-depth 8 samples (more depths coming soon))
			int filter = idat[pos]; //scan-line filter byte
			pos++; //skip filter type
			byte[] fil_row = new byte[bpr], raw_row = new byte[bpr]; //buffs
			
			for (int i = 0; i < fil_row.length; i++) {
				fil_row[i] = idat[pos+i]; //copy from flat byte[] into current row buff
			}
			
			pos += bpr; //step row
			
			for (int i = 0; i < fil_row.length; i++) { 
				switch(filter) {
					case 1: // Filter 1: Sub (reversed so, cur+left)
						 int left = (i >= bpp) ? raw_row[i - bpp]&0xff : 0; //promote into int and remove sign, handle first sample (uses 0 for prediction)
					     raw_row[i] = (byte)((fil_row[i] & 0xff) + left);
					break;
					
					case 2: // Filter 2: Up (reversed so, cur+up)
						int up = 0;
						if(prev_row != null) {
							up = (y > 0) ? prev_row[i]&0xff : 0; //same as above but handle no prev row
						}
						raw_row[i] = (byte)((fil_row[i] & 0xff) + up);
					break;
					
					case 3: // Filter 3: Average (reversed so, cur+avg(left,up))
						left = (i >= bpp) ? raw_row[i - bpp]&0xff : 0;
						up = 0;
						if(prev_row != null) {
							up = (y > 0) ? prev_row[i]&0xff : 0;
						}
						raw_row[i] = (byte) ((fil_row[i]&0xff) + ((left + up) / 2));
					break;
					
					case 4: // Filter 4: Paeth (reversed so, cur+paeth(left, up, upper-left))
						int ul = 0;
						left = (i >= bpp) ? raw_row[i - bpp]&0xff : 0;
						up = 0;
						if(prev_row != null) {
							up = (y > 0) ? prev_row[i]&0xff : 0;
							ul = (y > 0 && i >= bpp) ? prev_row[i-bpp]&0xff : 0;
						}
						raw_row[i] = (byte)(((fil_row[i]&0xff) + paeth(left, up, ul)));
					break;
					
					default: // No filter
						raw_row[i] = fil_row[i];
				}
			}
			
			prev_row = raw_row; //save prev row (some filters need this)
			
			image_rows.add(prev_row); //save unfiltered row
			
		}
		
		return image_rows;
	}
	
	public static int paeth(int a, int b, int c) { //paeth predictor
	    int p = a + b - c;
	    int pa = Math.abs(p - a);
	    int pb = Math.abs(p - b);
	    int pc = Math.abs(p - c);

	    if (pa <= pb && pa <= pc)
	        return a;
	    else if (pb <= pc)
	        return b;
	    else
	        return c;
	}
		
	public static PngChunk chunk(byte[] data, int pos) { //read from raw data and store into container
		
		if(data == null) {
			return null;
		}
		
		//png chunk format: length (4 bytes, big-endian), type (4 bytes, big-endian), data, crc
		int chunk_length = reconstruct_int(data[pos], data[pos+1], data[pos+2], data[pos+3]);
		int chunk_type = reconstruct_int(data[pos+4], data[pos+5], data[pos+6], data[pos+7]);
		
		if(chunk_type == PngChunk.IDAT || chunk_type == PngChunk.PLTE 
			|| chunk_type == PngChunk.TRNS || chunk_type == PngChunk.ZTXT) { //handle mandatory and selected ancillary chunks
			
			byte[] buff = new byte[chunk_length];

			for (int i = 0; i < buff.length; i++) {
			    buff[i] = data[pos + 8 + i]; //8 = length bytes (4) + type bytes (4)
			}
			
			PngChunk chnk = new PngChunk(buff, chunk_type, chunk_length); //store in container
			
			byte[] crc_result = crc32(chnk); //calculate crc
			
			if(!compare_part(data, crc_result, pos+8+chunk_length)) { //compare calculated crc to stored crc in chunck
				throw new RuntimeException("Invalid CRC!");
			}

			return chnk;
		}
		
		if(chunk_type == PngChunk.IEND) { //end chunk, no data or length
			System.out.println("End Chunk");
			return new PngChunk(null, chunk_type, 0);
		}
		
		//debug out: print skipped ancillary chunks
		System.out.printf("Skipping Chunk: %c%c%c%c%n", (char)((chunk_type >>> 24) & 0xff),
				(char)((chunk_type >>> 16) & 0xff), (char)((chunk_type >>> 8) & 0xff),
				(char)(chunk_type & 0xff));
			return new PngChunk(null, chunk_type, chunk_length);
		
	}
	
	public static byte[] crc32(PngChunk chunk) { //calculate crc32 using raw chunk data and length bytes
	    CRC32 crc = new CRC32();

	    crc.update(deconstruct_int(chunk.getType()));
	    crc.update(chunk.toArray());

	    return deconstruct_int((int) crc.getValue());
	}
	
	public static byte[] decompress(byte[] idat) throws Exception { //z-lib inflater helper func
		
		if(idat == null) {
			return null;
		}
		
	    Inflater inflater = new Inflater();
	    inflater.setInput(idat);

	    ByteArrayOutputStream out = new ByteArrayOutputStream();

	    byte[] buffer = new byte[1024];

	    while (!inflater.finished()) {
	        int count = inflater.inflate(buffer);
	        out.write(buffer, 0, count);
	    }

	    inflater.end();

	    return out.toByteArray();
	}
	
	public static int reconstruct_int(byte b1, byte b2, byte b3, byte b4) { //accumulate 4 bytes into 1 big-endian int
	    return ((b1 & 0xFF) << 24) |
	           ((b2 & 0xFF) << 16) |
	           ((b3 & 0xFF) << 8)  |
	           (b4 & 0xFF);
	}
	
	public static byte[] deconstruct_int(int value) { //turn 1 big-endian int into 4 bytes
	    return new byte[] {
	        (byte) (value >>> 24),
	        (byte) (value >>> 16),
	        (byte) (value >>> 8),
	        (byte) value
	    };
	}
	
	public static boolean compare_part(byte[] b1, byte[] b2, int b1_off) { //compare two byte[] for equality, terminating early if not equal
		
		int len = b1.length < b2.length ? b1.length : b2.length;
		
		for (int i = 0; i < len; i++) {
			if(b1[i+b1_off] != b2[i]) {
				return false;
			}
		}
		
		return true;
	}
	
}