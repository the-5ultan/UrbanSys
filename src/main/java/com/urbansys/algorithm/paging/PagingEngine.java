package com.urbansys.algorithm.paging;
import com.urbansys.model.Models.Paging; import java.util.*;
public final class PagingEngine {
 public Paging run(List<Integer> refs,int count,String algorithm){if(refs==null||refs.isEmpty()||count<1||refs.stream().anyMatch(x->x==null||x<0))throw new IllegalArgumentException("Use nonempty, nonnegative references and at least one frame");String a=algorithm.toUpperCase(Locale.ROOT);var frame=new ArrayList<Integer>();var states=new ArrayList<List<Integer>>();var last=new HashMap<Integer,Integer>();var fifo=new ArrayDeque<Integer>();int hit=0,fault=0;
  for(int i=0;i<refs.size();i++){int page=refs.get(i);if(frame.contains(page)){hit++;last.put(page,i);}else{fault++;if(frame.size()<count){frame.add(page);fifo.add(page);}else{final int at=i;int victim=switch(a){case "FIFO"->fifo.removeFirst();case "LRU"->frame.stream().min(Comparator.comparingInt(p->last.getOrDefault(p,-1))).orElseThrow();case "OPTIMAL"->frame.stream().max(Comparator.comparingInt(p->{int n=refs.subList(at+1,refs.size()).indexOf(p);return n<0?Integer.MAX_VALUE:n;})).orElseThrow();default->throw new IllegalArgumentException("Unknown paging algorithm: "+algorithm);};frame.remove((Integer)victim);frame.add(page);if(a.equals("FIFO"))fifo.add(page);}last.put(page,i);}states.add(List.copyOf(frame));}
  return new Paging(algorithm,count,List.copyOf(refs),hit,fault,List.copyOf(states)); }
 public boolean belady(List<Integer> refs,String algorithm){return run(refs,3,algorithm).faults()<run(refs,4,algorithm).faults();}
}
