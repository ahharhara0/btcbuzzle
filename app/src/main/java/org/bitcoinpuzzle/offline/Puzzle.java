package org.bitcoinpuzzle.offline;

public final class Puzzle {
    public final int id;
    public final String title, address, balance, startHex, endHex;
    public Puzzle(int id, String title, String address, String balance, String startHex, String endHex) {
        this.id=id; this.title=title; this.address=address; this.balance=balance; this.startHex=startHex; this.endHex=endHex;
    }
    @Override public String toString() { return "#"+id+" · "+title+" · "+balance+" BTC"; }
}
