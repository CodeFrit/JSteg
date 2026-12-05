//Copyright 2026 CodeFrit and JSteg contributors
//SPDX-License-Identifier: Apache-2.0
package pngutil;
import java.util.Arrays;

public class PngImage implements Cloneable { //Custom cloneable container class to store decoded png image
	
	private int channels = 3; //bit-depth coming soon
	private byte[][] image; //row-major image data
	private byte[] plte, trns; //plte array chunk, ancillary trns chunk
	private String[] ztxt; //Array to store ztxt pairs after decompression
	
	public PngImage(int channels, byte[][] image, byte[] plte, byte[] trns, String[] ztxt) {
		this.channels = channels;
		this.image = image;
		this.plte = plte;
		this.trns = trns;
		this.ztxt = ztxt;
	}
	
	@Override
	protected Object clone() throws CloneNotSupportedException { //simple clone func
	    PngImage imageClone = (PngImage) super.clone();

	    if (image != null) {
	        imageClone.image = Arrays.stream(image).map(arr -> arr.clone())
	                .toArray(byte[][]::new); //clean deepclone via streams
	    }

	    if (plte != null) {
	        imageClone.plte = plte.clone();
	    }

	    if (trns != null) {
	        imageClone.trns = trns.clone();
	    }

	    if (ztxt != null) {
	        imageClone.ztxt = ztxt.clone();
	    }

	    return imageClone;
	}

	public byte[][] getData(){
		return image;
	}

	public byte[] getPlte() {
		return plte;
	}

	public byte[] getTrns() {
		return trns;
	}

	public int getChannels() {
		return channels;
	}
	
	public int getWidth() { //width in pixels, each pixel is composed of bit-depth*channels
		return image[0].length / channels; //bit-depth is 8, other depths coming soon
	}
	
	public int getHeight() {
		return image.length;
	}

	public String[] getZtxt() {
		return ztxt;
	}
	
	public void setZtxt(String[] ztxt) {
		this.ztxt = ztxt;
	}
}