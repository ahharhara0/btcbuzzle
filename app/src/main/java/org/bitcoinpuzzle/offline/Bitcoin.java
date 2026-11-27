package org.bitcoinpuzzle.offline;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.Arrays;

/** Minimal, dependency-free secp256k1 + legacy P2PKH address derivation. */
public final class Bitcoin {
    private static final BigInteger P=new BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F",16);
    private static final BigInteger N=new BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141",16);
    private static final BigInteger GX=new BigInteger("79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798",16);
    private static final BigInteger GY=new BigInteger("483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8",16);
    private static final BigInteger ZERO=BigInteger.ZERO;
    private static final Point INF=new Point(null,null,true), G=new Point(GX,GY,false);
    private static final String ALPHABET="123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final class Point { final BigInteger x,y; final boolean inf; Point(BigInteger x,BigInteger y,boolean i){this.x=x;this.y=y;this.inf=i;} }
    public static String address(BigInteger key) throws Exception {
        if(key.signum()<=0 || key.compareTo(N)>=0) throw new IllegalArgumentException("Private scalar is outside secp256k1 range");
        Point q=mul(G,key);
        byte[] pub=new byte[33]; pub[0]=(byte)(q.y.testBit(0)?3:2); byte[] x=to32(q.x); System.arraycopy(x,0,pub,1,32);
        byte[] h=ripemd160(sha(pub)); byte[] payload=new byte[25]; payload[0]=0; System.arraycopy(h,0,payload,1,20);
        byte[] check=sha(sha(Arrays.copyOf(payload,21))); System.arraycopy(check,0,payload,21,4);
        return b58(payload);
    }
    public static String compressedWif(BigInteger key) throws Exception {
        if(key.signum()<=0 || key.compareTo(N)>=0) throw new IllegalArgumentException("Private scalar is outside secp256k1 range");
        byte[] payload=new byte[34]; payload[0]=(byte)0x80; System.arraycopy(to32(key),0,payload,1,32); payload[33]=1;
        byte[] check=sha(sha(payload)); byte[] full=Arrays.copyOf(payload,38); System.arraycopy(check,0,full,34,4); return b58(full);
    }
    private static Point mul(Point p,BigInteger k) {
        Point r=INF, a=p;
        for(int i=0;i<k.bitLength();i++){ if(k.testBit(i)) r=add(r,a); a=add(a,a); }
        return r;
    }
    private static Point add(Point a,Point b) {
        if(a.inf)return b; if(b.inf)return a;
        if(a.x.equals(b.x) && a.y.add(b.y).mod(P).equals(ZERO))return INF;
        BigInteger m;
        if(a.x.equals(b.x)) m=a.x.multiply(a.x).multiply(BigInteger.valueOf(3)).multiply(a.y.shiftLeft(1).modInverse(P)).mod(P);
        else m=b.y.subtract(a.y).mod(P).multiply(b.x.subtract(a.x).mod(P).modInverse(P)).mod(P);
        BigInteger x=m.multiply(m).subtract(a.x).subtract(b.x).mod(P);
        BigInteger y=m.multiply(a.x.subtract(x)).subtract(a.y).mod(P);
        return new Point(x,y,false);
    }
    private static byte[] sha(byte[] b)throws Exception{return MessageDigest.getInstance("SHA-256").digest(b);}
    private static final int[] R1={0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,7,4,13,1,10,6,15,3,12,0,9,5,2,14,11,8,3,10,14,4,9,15,8,1,2,7,0,6,13,11,5,12,1,9,11,10,0,8,12,4,13,3,7,15,14,5,6,2,4,0,5,9,7,12,2,10,14,1,3,8,11,6,15,13};
    private static final int[] R2={5,14,7,0,9,2,11,4,13,6,15,8,1,10,3,12,6,11,3,7,0,13,5,10,14,15,8,12,4,9,1,2,15,5,1,3,7,14,6,9,11,8,12,2,10,0,4,13,8,6,4,1,3,11,15,0,5,12,2,13,9,7,10,14,12,15,10,4,1,5,8,7,6,2,13,14,0,3,9,11};
    private static final int[] S1={11,14,15,12,5,8,7,9,11,13,14,15,6,7,9,8,7,6,8,13,11,9,7,15,7,12,15,9,11,7,13,12,11,13,6,7,14,9,13,15,14,8,13,6,5,12,7,5,11,12,14,15,14,15,9,8,9,14,5,6,8,6,5,12,9,15,5,11,6,8,13,12,5,12,13,14,11,8,5,6};
    private static final int[] S2={8,9,9,11,13,15,15,5,7,7,8,11,14,14,12,6,9,13,15,7,12,8,9,11,7,7,12,7,6,15,13,11,9,7,15,11,8,6,6,14,12,13,5,14,13,13,7,5,15,5,8,11,14,14,6,14,6,9,12,9,12,5,15,8,8,5,12,9,12,5,14,6,8,13,6,5,15,13,11,11};
    private static byte[] ripemd160(byte[] input){
        long bitLen=(long)input.length*8; int padded=((input.length+9+63)/64)*64; byte[] msg=Arrays.copyOf(input,padded);msg[input.length]=(byte)0x80;for(int i=0;i<8;i++)msg[padded-8+i]=(byte)(bitLen >>> (8*i));
        int h0=0x67452301,h1=0xefcdab89,h2=0x98badcfe,h3=0x10325476,h4=0xc3d2e1f0;
        for(int off=0;off<padded;off+=64){int[] x=new int[16];for(int i=0;i<16;i++)x[i]=(msg[off+4*i]&255)|((msg[off+4*i+1]&255)<<8)|((msg[off+4*i+2]&255)<<16)|(msg[off+4*i+3]<<24);
            int al=h0,bl=h1,cl=h2,dl=h3,el=h4,ar=h0,br=h1,cr=h2,dr=h3,er=h4;
            for(int j=0;j<80;j++){int rl=j/16;int tl=Integer.rotateLeft(al+f(rl,bl,cl,dl)+x[R1[j]]+k(rl),S1[j])+el;al=el;el=dl;dl=Integer.rotateLeft(cl,10);cl=bl;bl=tl;int rr=4-j/16;int tr=Integer.rotateLeft(ar+f(rr,br,cr,dr)+x[R2[j]]+kk(rl),S2[j])+er;ar=er;er=dr;dr=Integer.rotateLeft(cr,10);cr=br;br=tr;}
            int t=h1+cl+dr;h1=h2+dl+er;h2=h3+el+ar;h3=h4+al+br;h4=h0+bl+cr;h0=t;
        }
        byte[] out=new byte[20];int[] hs={h0,h1,h2,h3,h4};for(int i=0;i<5;i++)for(int j=0;j<4;j++)out[i*4+j]=(byte)(hs[i] >>> (8*j));return out;
    }
    private static int f(int r,int x,int y,int z){switch(r){case 0:return x^y^z;case 1:return(x&y)|(~x&z);case 2:return(x|~y)^z;case 3:return(x&z)|(y&~z);default:return x^(y|~z);}}
    private static int k(int r){return r==0?0:r==1?0x5a827999:r==2?0x6ed9eba1:r==3?0x8f1bbcdc:0xa953fd4e;}
    private static int kk(int r){return r==0?0x50a28be6:r==1?0x5c4dd124:r==2?0x6d703ef3:r==3?0x7a6d76e9:0;}
    private static byte[] to32(BigInteger n){byte[] b=n.toByteArray(),o=new byte[32]; int from=Math.max(0,b.length-32),len=Math.min(32,b.length);System.arraycopy(b,from,o,32-len,len);return o;}
    private static String b58(byte[] input){ BigInteger n=new BigInteger(1,input),base=BigInteger.valueOf(58);StringBuilder s=new StringBuilder();while(n.signum()>0){BigInteger[]q=n.divideAndRemainder(base);s.append(ALPHABET.charAt(q[1].intValue()));n=q[0];}for(byte b:input){if(b==0)s.append('1');else break;}return s.reverse().toString(); }
    private Bitcoin(){}
}
