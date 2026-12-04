package com.atc.gui;

import com.atc.model.FlightRequest;
import com.atc.model.Runway;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class RunwayTimelinePanel extends JPanel{
    private List<Runway> runways = new ArrayList<>();
    private List<FlightRequest> scheduledFlights = new ArrayList<>();
    private static final int ROW_HEIGHT = 70;
    private static final int TIME_SCALE = 3; //1 don vi tg = 3px

    public RunwayTimelinePanel(){
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(1200, 400));
    }
    public void updateTimeline(List<Runway> runways, List<FlightRequest> scheduledFlights){
        this.runways = (runways != null) ? runways: new ArrayList<>();
        this.scheduledFlights = (scheduledFlights != null) ? scheduledFlights: new ArrayList<>();
        repaint();
    }
    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int startY = 40;

        //ve truc thoi gian
        g2.setColor(Color.GRAY);
        g2.drawLine(120,25,getWidth() - 20,25);
        for (int t =0; t<=500; t+=50){
            int x =120+t * TIME_SCALE;
            g2.drawLine(x,20,x,25);
            g2.drawString(t+"s", x-10,15);
        }
        if(runways.isEmpty()){
            g2.setColor(Color.DARK_GRAY);
            g2.drawString("No runway scripts yet. Press the ‘Scenario Load’ button to get started.", 150,100);
            return;
        }
        //draw runway
        for (int i =0; i< runways.size(); i++){
            Runway r = runways.get(i);
            int y = startY +i * ROW_HEIGHT;

            //runway label
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("SansSerif", Font.BOLD, 14));
            g2.drawString(r.getRunwayId(),20,y+35);

            //runway floor
            if(r.isAvailable()){
                g2.setColor(new Color(240,243,246));
            }else{
                g2.setColor(new Color(255,230,230));//lightred
            }
            g2.fillRect(100,y+10,getWidth() - 120, 40);
            g2.setColor(Color.LIGHT_GRAY);
            g2.drawRect(100,y+10,getWidth() - 120, 40);

            if(!r.isAvailable()){
                g2.setColor(Color.RED);
                g2.drawString("CLOSING", 110, y+35);
            }
        }
        //ve cac slot bay distributed
        for(FlightRequest f : scheduledFlights){
            if(f.getStatus() != FlightRequest.FlightStatus.SCHEDULED || f.getAssignedRunwayId() == null){
                continue;
            }
            int runwayIndex = getRunwayIndex(f.getAssignedRunwayId());
            if (runwayIndex < 0) continue;

            int y = startY + runwayIndex * ROW_HEIGHT + 15;
            int x = 120 + f.getScheduledTime() *TIME_SCALE;
            int width = Math.max(35, (f.getOperation() == FlightRequest.Operation.LANDING ? 40:30));

            //priority colored
            if(f.getPriority() == FlightRequest.Priority.EMERGENCY){
                g2.setColor(new Color(220,53,69));//emergenced red
            }else if(f.getPriority() == FlightRequest.Priority.HIGH_CONNECT){
                g2.setColor(new Color(255,193,7));//yellow- uu tien noi chuyen
            }else{
                g2.setColor(new Color(40,167,69));//green - normal
            }
            g2.fillRoundRect(x,y,width,30,8,8);
            g2.setColor(Color.BLACK);
            g2.drawRoundRect(x,y,width,30,8,8);

            //write flight ID on slot
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.drawString(f.getFlightId(), x+4, y+18);
        }
    }
    private int getRunwayIndex(String runwayId){
        for(int i =0; i< runways.size(); i++){
            if(runways.get(i).getRunwayId(). equals(runwayId))
                return i;
        }
        return -1;
    }
}
