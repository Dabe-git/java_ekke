using System.Windows;
using ParkingApp.ViewModels;

namespace ParkingApp;

public partial class MainWindow : Window
{
    public MainWindow()
    {
        InitializeComponent();
        DataContext = new MainViewModel();
    }
}
