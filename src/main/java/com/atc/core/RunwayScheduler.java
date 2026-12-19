package com.atc.core;

import com.atc.model.FlightRequest;
import com.atc.model.Runway;
import com.atc.model.SeparationMatrix;
import java.util.List;

public interface RunwayScheduler{
    /* lap lich cat ha canh 
    flight: danh sach chuyen bay can lap linh trinh
    runway: danh sach duong bang kha dung
    matrix: ma tran tg an toan
    return: danh sach cac chuyen bay da duoc gan duong bang va thoi diem thuc thi(scheduletime)*/

    List<FlightRequest> schedule(List<FlightRequest> flights, List<Runway> runways, SeparationMatrix matrix);
}