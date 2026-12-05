//Copyright 2026 CodeFrit and JSteg contributors
//SPDX-License-Identifier: Apache-2.0
package pngutil;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.zip.*;

public class PngEncoder {
	
	public static byte[] write_image(PngImage image, String path) throws Exception {
		
		System.out.println("Encoding image...");
		
		ByteArrayOutputStream sink = new ByteArrayOutputStream();
		
		sink.write(PngDecoder.PNG_SIGNATURE);
		
		ByteArrayOutputStream ihdr = new ByteArrayOutputStream(13);

		ihdr.write(PngDecoder.deconstruct_int(image.getWidth()));
		ihdr.write(PngDecoder.deconstruct_int(image.getHeight()));
		ihdr.write(8); // bit depth: always 8 (other depths coming soon)
	    ihdr.write(getColorType(image));
	    ihdr.write(0); // compression method (0 = zlib, zlib is the only method used in the current PNG spec)
	    ihdr.write(0); // filter method (0 = None, IHDR has no filter)
	    ihdr.write(0); // interlace method (encoder does not support adam7)
		
		PngChunk ihdr_chunk = new PngChunk(ihdr.toByteArray(), PngChunk.IHDR, 13);
		//IHDR is always 13 bytes
		
		int bpp = image.getChannels(); //byte per pixel (at depth 8, bpp = channels)
		int bpr = image.getWidth() * image.getChannels(); //channels*8*width in pixels (8 = depth, other depths coming soon)
		
		//debug out
		System.out.println("width      = " + image.getWidth());
		System.out.println("height     = " + image.getHeight());
		System.out.println("bitDepth   = 8");
		System.out.println("colorType  = " + getColorType(image));
		System.out.println("channels   = " + image.getChannels());
		System.out.println("bpp        = " + bpp);
		System.out.println("bpr        = " + bpr);
		System.out.println("Interlace  = 0");
		
		sink.writeBytes(serialize_chunk(ihdr_chunk));
		
		if (image.getPlte() != null) { //handle palette chunk (no need to deflate)
		    byte[] plte = image.getPlte();

		    PngChunk plte_chunk = new PngChunk(plte, PngChunk.PLTE, plte.length); //create container
		    System.out.println("Writing Chunk: PLTE");
		    sink.writeBytes(serialize_chunk(plte_chunk)); //write container
		}
		
		if (image.getTrns() != null) { //handle transparency chunk (no need to deflate)
		    byte[] trns = image.getTrns();

		    PngChunk trns_chunk = new PngChunk(trns, PngChunk.TRNS, trns.length); //create container
		    System.out.println("Writing Chunk: tRNS");
		    sink.writeBytes(serialize_chunk(trns_chunk)); //write container
		}
		
		if (image.getZtxt().length > 0) { //handle ztxt pairs
		    String[] ztxt_strings = image.getZtxt();
		    ByteArrayOutputStream text_buff = new ByteArrayOutputStream();

		    for (int i = 0; i < ztxt_strings.length; i += 2) { //step through k,v
		        text_buff.write(ztxt_strings[i].getBytes(StandardCharsets.ISO_8859_1)); //write k (infalted) to buff
		        text_buff.write(0); //write \0 to buff
		        text_buff.write(0); //write \0 to buff

		        text_buff.write(
		        	compress(ztxt_strings[i+1].getBytes(StandardCharsets.ISO_8859_1))); //write v (defalted) to buff

		        byte[] ztxt = text_buff.toByteArray(); //dump buff
		        text_buff.reset(); //for next pair

		        PngChunk ztxt_chunk = new PngChunk(ztxt, PngChunk.ZTXT, ztxt.length); //create container

		        System.out.println("Writing Chunk: zTXt");
		        sink.writeBytes(serialize_chunk(ztxt_chunk)); //write container
		    }
		}
		
		byte[] rows = filter_rows(image.getData(), bpp); //turn raw rows into filtered scanlines
		byte[] compressed = compress(rows); //compress scanlines
		PngChunk idat_chunk = new PngChunk(compressed, PngChunk.IDAT, compressed.length); //create container
		sink.writeBytes(serialize_chunk(idat_chunk)); //write container
		
		PngChunk iend_chunk = new PngChunk(new byte[0], PngChunk.IEND, 0); //create IEND chunk container to mark EOF
		
		System.out.println("End Chunk");
		sink.writeBytes(serialize_chunk(iend_chunk));
		
		byte[] fin = sink.toByteArray(); //dump sink
		
		if(path != null && !path.isEmpty()) {
			Files.write(Paths.get(path), fin); //write to file if path provided
		}
		
		System.out.println("rows       = " + image.getHeight());
		System.out.println("cols       = " + image.getWidth()*image.getChannels());
		
		return fin; //else return dumped buff
	}
	
	public static byte[] filter_rows(byte[][] image, int bpp) throws Exception { //turn raw image rows into filtered scanline rows (at bit-depth 8 (more depths coming soon)

	    ByteArrayOutputStream out = new ByteArrayOutputStream(); //scanline buff

	    byte[] previous = null;

	    for (byte[] row : image) { //row-major scanline filtering ( bit-depth 8 samples (more depths coming soon)

	        // Filter 0: None
	        byte[] bestRow = row.clone();
	        int bestScore = score(bestRow);
	        int bestFilter = 0; //filter byte

	        // Reusable buffer
	        byte[] filtered = new byte[row.length];

	        // Filter 1: Sub
	        for (int i = 0; i < row.length; i++) { //pred = cur - left
	            int left = (i >= bpp) ? row[i - bpp] & 0xff : 0; //promote into int and remove sign, handle first sample (uses 0 for prediction)

	            filtered[i] = (byte) ((row[i] & 0xff) - left);
	        }

	        int score = score(filtered); //Use sum of lowest residual errors scoring

	        if (score < bestScore) { //check if score is better and saved best score and row
	            bestScore = score;
	            bestRow = filtered.clone();
	            bestFilter = 1;
	        }

	        // Filter 2: Up
	        for (int i = 0; i < row.length; i++) { //pred = cur-up
	            int up = (previous != null) ? previous[i] & 0xff : 0; //same as above but handle no prev row

	            filtered[i] = (byte) ((row[i] & 0xff) - up);
	        }

	        score = score(filtered);

	        if (score < bestScore) {
	            bestScore = score;
	            bestRow = filtered.clone();
	            bestFilter = 2;
	        }

	        // Filter 3: Average
	        for (int i = 0; i < row.length; i++) { //pred = cur-avg(left,up)
	            int left = (i >= bpp) ? row[i - bpp] & 0xff : 0;

	            int up = 0;
	            if (previous != null) {
	                up = previous[i] & 0xff;
	            }

	            filtered[i] = (byte) ((row[i] & 0xff) - ((left + up) / 2));
	        }

	        score = score(filtered);

	        if (score < bestScore) {
	            bestScore = score;
	            bestRow = filtered.clone();
	            bestFilter = 3;
	        }

	        // Filter 4: Paeth
	        for (int i = 0; i < row.length; i++) { //pred = cur+paeth(left, up, upper-left)
	            int left = (i >= bpp) ? row[i - bpp] & 0xff : 0;

	            int up = 0;
	            int ul = 0;

	            if (previous != null) {
	                up = previous[i] & 0xff;
	                ul = (i >= bpp) ? previous[i - bpp] & 0xff : 0;
	            }

	            filtered[i] = (byte) ((row[i] & 0xff) - PngDecoder.paeth(left, up, ul));
	        }

	        score = score(filtered);

	        if (score < bestScore) {
	            bestScore = score;
	            bestRow = filtered.clone();
	            bestFilter = 4;
	        }

	        out.write(bestFilter); //scanline format: filter type, data
	        out.write(bestRow);

	        previous = row; //save previous row (some filters need this)
	    }

	    return out.toByteArray(); //dump buff
	}
	
	public static byte[] serialize_chunk(PngChunk chunk) { //read chunk container and write as png format
	    ByteArrayOutputStream buffer = new ByteArrayOutputStream(chunk.getLength() + 12); //+12 bytes for type(4), length(4), crc(4)

	    buffer.writeBytes(PngDecoder.deconstruct_int(chunk.getLength()));
	    buffer.writeBytes(PngDecoder.deconstruct_int(chunk.getType()));
	    buffer.writeBytes(chunk.toArray());
	    buffer.writeBytes(PngDecoder.crc32(chunk));

	    return buffer.toByteArray();
	}
	
	public static byte[] compress(byte[] data) throws Exception { //z-lib deflate helper func
	    if (data == null) {
	        return null;
	    }

	    Deflater deflater = new Deflater();
	    deflater.setInput(data);
	    deflater.finish();

	    ByteArrayOutputStream out = new ByteArrayOutputStream();

	    byte[] buffer = new byte[1024];

	    while (!deflater.finished()) {
	        int count = deflater.deflate(buffer);
	        out.write(buffer, 0, count);
	    }

	    deflater.end();

	    return out.toByteArray();
	}
	
	public static int score(byte[] row) { //Lowest Sum of Residual Errors. Lower is better (loss func)
	    int score = 0;

	    for (byte b : row) {
	        score += Math.abs((int) b);
	    }

	    return score;
	}
	
	public static int getColorType(PngImage image) { //Map channel count to color type
	    if (image.getPlte() != null) { //handle plte images (they have 3 channels like rgb)
	        return 3;
	    }

	    return switch (image.getChannels()) {
	        case 1 -> 0; // grayscale
	        case 2 -> 4; // grayscale + alpha
	        case 3 -> 2; // RGB
	        case 4 -> 6; // RGBA
	        default -> throw new IllegalArgumentException(
	            "Unsupported channel count: " + image.getChannels()
	        );
	    };
	}
	
}