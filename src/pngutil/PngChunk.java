//Copyright 2026 CodeFrit and JSteg contributors
//SPDX-License-Identifier: Apache-2.0
package pngutil;

public class PngChunk { //simple container class to store pngchunk data
	
	private byte[] data = null;
	private int type = -1, length = -1;
	
	//big endian hex values of chunk types after accumulating the 4 type bytes
	public static final int IDAT = 0x49444154, IEND = 0x49454E44, 
		PLTE = 0x504C5445, TRNS = 0x74524E53, ZTXT = 0x7A545874, IHDR = 0x49484452; 
	
	public PngChunk(byte[] data, int type, int length) {
		this.data = data;
		this.type = type;
		this.length = length;
	}

	
	public byte[] toArray() {
		return data;
	}


	public int getType() {
		return type;
	}


	public int getLength() {
		return length;
	}
	
}